import {type ChangeEvent, useCallback, useEffect, useMemo, useRef, useState} from "react";
import {
    Box,
    Button,
    Checkbox,
    Chip,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    Divider,
    FormControlLabel,
    IconButton,
    Paper,
    Stack,
    TextField,
    Typography,
} from "@mui/material";

import FormatBoldIcon from "@mui/icons-material/FormatBold";
import FormatItalicIcon from "@mui/icons-material/FormatItalic";
import FormatUnderlinedIcon from "@mui/icons-material/FormatUnderlined";
import ImageIcon from '@mui/icons-material/Image';
import {type Attachment, type CalendarInvite} from "@/api/model";
import SendIcon from "@mui/icons-material/Send";
import {LocalizationProvider} from "@mui/x-date-pickers/LocalizationProvider";
import {AdapterDayjs} from "@mui/x-date-pickers/AdapterDayjs";
import {DateTimePicker} from "@mui/x-date-pickers/DateTimePicker";
import type {Dayjs} from "dayjs";
import dayjs from "dayjs";
import {FileDropzone} from "@/components/FileDropzone";
import {PageHeader} from "@/components/PageHeader";
import ReceiverSelector, {type Receiver} from "@/pages/email/ReceiverSelector.tsx";
import {useSendEmail} from "@/api/generated/mitgliederverwaltung.ts";
import {useUserContext} from "@/context/UserContext";
import {EditorContent, useEditor, useEditorState} from '@tiptap/react';
import { EditorView } from '@tiptap/pm/view';
import StarterKit from '@tiptap/starter-kit';
import Underline from '@tiptap/extension-underline';
import Link from '@tiptap/extension-link';
import ResizableImage from 'tiptap-extension-resize-image';
import {getErrorMessage} from "@/utils/errorHandler.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";

const MAX_SUBJECT_LENGTH = 64;

const MAX_TOTAL_ATTACHMENT_BYTES = 10 * 1024 * 1024; //10MB

const ALLOWED_ATTACHMENT_EXTENSIONS = new Set([
    ".png",
    ".jpg",
    ".jpeg",
    ".pdf",
    ".doc",
    ".docx",
    ".xls",
    ".xlsx",
    ".csv",
    ".txt",
    ".zip",
]);

const EMAIL_REGEX = /^[a-z0-9._+-]+@[a-z0-9.-]+\.[a-z]{2,}$/i;

function isValidEmail(value: string) {
    return EMAIL_REGEX.test(value);
}

/**
 * Validates calendar invite fields
 * @param inviteData The calendar invite data
 * @param isEnabled Whether the calendar invite is enabled
 * @returns object with field errors
 */
const validateCalendarInvite = (
    inviteData: { title?: string; startTime?: string; endTime?: string },
    isEnabled: boolean
): Record<string, string> => {
    const errors: Record<string, string> = {};

    if (!isEnabled) {
        return errors;
    }
    if (!inviteData.title?.trim()) {
        errors['title'] = "Titel ist erforderlich";
    }

    validateCalendarStartTimeField(inviteData.startTime, errors);
    validateCalendarEndTimeField(inviteData.startTime, inviteData.endTime, errors);

    return errors;
};

const validateCalendarStartTimeField = (startTime: string | undefined, errors: Record<string, string>) => {
    if (!startTime) {
        errors['startTime'] = "Startzeit ist erforderlich";
        return;
    }
    const startDate = dayjs(startTime);
    const today = dayjs().startOf('day');
    if (startDate.isBefore(today)) {
        errors['startTime'] = "Startdatum darf nicht in der Vergangenheit liegen";
    }
};

const validateCalendarEndTimeField = (
    startTime: string | undefined,
    endTime: string | undefined,
    errors: Record<string, string>
) => {
    if (!endTime) {
        errors['endTime'] = "Endzeit ist erforderlich";
        return;
    }
    if (!startTime) {
        return;
    }
    const startDate = dayjs(startTime);
    const endDate = dayjs(endTime);
    if (endDate.isBefore(startDate) || endDate.isSame(startDate)) {
        errors['endTime'] = "Enddatum muss nach dem Startdatum liegen";
    }
};

/**
 * Validates calendar invite time field changes
 * @param field The field that changed ("startTime" or "endTime")
 * @param newValue The new datetime value
 * @param currentInvite The current calendar invite data
 * @param previousErrors The previous validation errors
 * @returns object with updated field errors
 */
const validateCalendarTimeChange = (
    field: "startTime" | "endTime",
    newValue: Dayjs | null,
    currentInvite: { startTime?: string; endTime?: string },
    previousErrors: Record<string, string>
): Record<string, string> => {
    const errors = {...previousErrors};

    if (!newValue?.isValid()) {
        if (!newValue) {
            delete errors[field];
        }
        return errors;
    }

    const newDateTime = newValue;
    const today = dayjs().startOf('day');

    if (field === "startTime") {
        validateCalendarStartTime(newDateTime, today, errors);
    } else {
        validateCalendarEndTime(newDateTime, currentInvite, errors);
    }

    return errors;
};

const validateCalendarStartTime = (newDateTime: Dayjs, today: Dayjs, errors: Record<string, string>) => {
    if (newDateTime.isBefore(today)) {
        errors['startTime'] = "Startdatum darf nicht in der Vergangenheit liegen";
    } else {
        delete errors['startTime'];
    }
};

const validateCalendarEndTime = (
    newDateTime: Dayjs,
    currentInvite: { startTime?: string },
    errors: Record<string, string>
) => {
    if (!currentInvite.startTime) {
        delete errors['endTime'];
        return;
    }

    const startDate = dayjs(currentInvite.startTime);
    if (newDateTime.isBefore(startDate) || newDateTime.isSame(startDate)) {
        errors['endTime'] = "Enddatum muss nach dem Startdatum liegen";
    } else {
        delete errors['endTime'];
    }
};

/**
 * Creates a shouldDisableDate function for end date picker in calendar invites
 * Disables dates that are before the start date
 * @param startDate The start date
 * @returns function that returns true if date should be disabled
 */
const createShouldDisableEndDateFn = (startDate?: string) => (date: Dayjs): boolean => {
    if (!startDate) {
        return date.isBefore(dayjs().startOf('day'));
    }
    return date.isBefore(dayjs(startDate).startOf('day'));
};

const ATTACHMENT_ACCEPT = Array.from(ALLOWED_ATTACHMENT_EXTENSIONS).join(",");

// Returns the lowercase file extension, or an empty string when none exists.
function getExtension(fileName: string) {
    const lastDotIndex = fileName.lastIndexOf(".");
    if (lastDotIndex < 0) {
        return "";
    }

    return fileName.slice(lastDotIndex).toLowerCase();
}

// Formats bytes into a readable MB value for the attachment UI.
function formatSize(bytes: number) {
    return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

// Converts a file to base64 content so it can be sent as API attachment payload.
function fileToBase64(file: File): Promise<string> {
    return new Promise((resolve, reject) => {
        const reader = new FileReader();

        reader.onload = () => {
            if (typeof reader.result !== "string") {
                reject(new Error("Datei konnte nicht gelesen werden."));
                return;
            }

            const [, base64 = ""] = reader.result.split(",", 2);
            resolve(base64);
        };

        reader.onerror = () => {
            reject(reader.error ?? new Error("Datei konnte nicht gelesen werden."));
        };

        reader.readAsDataURL(file);
    });
}

// Helper function to get toolbar button styles based on active state.
const getToolbarStyles = (active: boolean) => ({
    color: active ? 'primary.main' : 'default',
    backgroundColor: active ? 'action.selected' : 'transparent',
});

export default function Email() {
    const {currentUser} = useUserContext();
    // States for the email form
    const [sendCopyToSelf, setSendCopyToSelf] = useState(true);
    const [addCalendarInvite, setAddCalendarInvite] = useState(false);
    const [subject, setSubject] = useState("");
    const [subjectError, setSubjectError] = useState<string>("");
    const [body, setBody] = useState("");
    const [bodyError, setBodyError] = useState<string>("");
    const [replyToEmail, setReplyToEmail] = useState("");
    const [replyToEmailError, setReplyToEmailError] = useState<string>("");
    const [calendarInvite, setCalendarInvite] = useState<CalendarInvite>({
        title: "",
        description: "",
        location: "",
        startTime: "",
        endTime: "",
    });
    const [selectedReceivers, setSelectedReceivers] = useState<Receiver[]>([]);
    const [attachedFiles, setAttachedFiles] = useState<File[]>([]);
    const [attachmentError, setAttachmentError] = useState<string | null>(null);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);
    const [errorMessage, setErrorMessage] = useState<string | null>(null);
    const [calendarErrors, setCalendarErrors] = useState<Record<string, string>>({});
    const fileInputRef = useRef<HTMLInputElement | null>(null);
    const [imageDialogOpen, setImageDialogOpen] = useState(false);
    const [imageUrl, setImageUrl] = useState('');

    const editorInstanceRef = useRef<ReturnType<typeof useEditor>>(null);

    const handleImagePaste = useCallback((_view: EditorView, event: ClipboardEvent): boolean => {
        // check if the clipboard contains an image
        const items = event.clipboardData?.items;
        if (!items) {
            return false;
        }

        // check if any of the items is an image
        const imageItem = Array.from(items).find(item => item.type.startsWith('image/'));
        if (!imageItem) {
            return false;
        }

        event.preventDefault();
        const file = imageItem.getAsFile();
        if (!file) {
            return false;
        }

        // read the image file as a data URL and insert it into the editor (Text field)
        const reader = new FileReader();
        reader.onload = (e) => {
            const src = e.target?.result as string;
            if (src) {
                editorInstanceRef.current?.chain().focus().setImage({ src }).run();
            }
        };
        reader.readAsDataURL(file);
        return true;
    }, []);

    // Initialize the rich text editor with the necessary extensions and an onUpdate handler to keep the body state in sync and perform validation.
    const editorRef = useEditor({
        extensions: [
            StarterKit,
            Underline,
            Link.configure({
                openOnClick: false,
                autolink: true,
                HTMLAttributes: { class: 'editor-link' }
            }),
            ResizableImage,
        ],
        content: '',
        editorProps: {
            handlePaste: handleImagePaste,
        },
        onUpdate: (props) => {
            const html = props.editor.getHTML();
            const text = props.editor.getText();
            setBody(html);
            setBodyError(text.trim() ? "" : "Nachrichtentext ist erforderlich");
        },
    });

    useEffect(() => {
        editorInstanceRef.current = editorRef;
    }, [editorRef]);

    // Selector for the rich text editor state, which is used to determine the active formatting for the toolbar buttons.
    const editorState = useEditorState({
        editor: editorRef,
        selector: ({editor}) => ({
            isBold: editor.isActive('bold'),
            isItalic: editor.isActive('italic'),
            isUnderline: editor.isActive('underline'),
        }),
    });

    // Hook for sending the email, which will be called when the user submits the form.
    const sendEmailMutation = useSendEmail();

    const totalAttachmentBytes = useMemo(() => {
        return attachedFiles.reduce((sum, file) => sum + file.size, 0);
    }, [attachedFiles]);

    /**
     * Handler for when the start or end time of the calendar invite changes, which updates the calendarInvite state
     * and performs validation to ensure start time is not in the past and end time is after start time.
     * @param field The field that changed, either "startTime" or "endTime".
     * @returns a function that takes the new value of the date/time picker and updates the state and validation accordingly.
     */
    const onTimeChange = (field: "startTime" | "endTime") => (newValue: Dayjs | null) => {
        const updatedInvite = {
            ...calendarInvite,
            [field]: newValue ? newValue.toISOString() : "",
        };

        setCalendarInvite(updatedInvite);

        // Validate calendar on change
        const updatedErrors = validateCalendarTimeChange(field, newValue, updatedInvite, calendarErrors);
        setCalendarErrors(updatedErrors);
    };

    // Validates type and cumulative size before adding a dropped/selected file.
    async function handleFileDrop(file: File | undefined): Promise<boolean> {
        if (!file) {
            return false;
        }

        const extension = getExtension(file.name);
        if (!ALLOWED_ATTACHMENT_EXTENSIONS.has(extension)) {
            setAttachmentError("Ungültiger Dateityp. Erlaubt sind PNG, JPG, JPEG, PDF, DOC, DOCX, XLS, XLSX, CSV, TXT und ZIP.");
            return false;
        }

        if (totalAttachmentBytes + file.size > MAX_TOTAL_ATTACHMENT_BYTES) {
            setAttachmentError("Die Gesamtgrösse aller Anhänge darf maximal 10 MB betragen.");
            return false;
        }

        setAttachedFiles((prev) => [...prev, file]);
        setAttachmentError(null);

        return true;
    }

    // Handles file picker selection and resets the input so the same file can be selected again.
    async function handleFileInputChange(event: ChangeEvent<HTMLInputElement>) {
        const selectedFile = event.target.files?.[0];
        await handleFileDrop(selectedFile);
        event.target.value = "";
    }

    // Removes one attachment from the list and clears any previous validation error.
    function handleRemoveAttachment(indexToRemove: number) {
        setAttachedFiles((prev) => prev.filter((_, index) => index !== indexToRemove));
        setAttachmentError(null);
    }

    /**
     * Validates the subject field.
     * Subject must not be empty and must not exceed MAX_SUBJECT_LENGTH characters.
     */
    const validateSubject = (value: string): string => {
        if (!value.trim()) {
            return "Betreff ist erforderlich";
        }
        if (value.length > MAX_SUBJECT_LENGTH) {
            return `Betreff darf max. ${MAX_SUBJECT_LENGTH} Zeichen lang sein (${value.length}/${MAX_SUBJECT_LENGTH})`;
        }
        return "";
    }

    /**
     * Validates the body field.
     * Body must not be empty.
     */
    const validateBody = (): string => {
        const text = editorRef?.getText() ?? "";
        return text.trim() ? "" : "Nachrichtentext ist erforderlich";
    };

    // Handler functions for the rich text editor buttons, which toggle the respective formatting on the selected text.
    const handleBold = () => editorRef?.chain().focus().toggleBold().run();
    const handleItalic = () => editorRef?.chain().focus().toggleItalic().run();
    const handleUnderline = () => editorRef?.chain().focus().toggleUnderline().run();
    const handleImage = () => {
        setImageDialogOpen(true);
    };
    const insertImage = () => {
        if (imageUrl.trim()) {
            editorRef?.chain().focus().setImage({src: imageUrl}).run();
            setImageUrl('');
            setImageDialogOpen(false);
        }
    };

    /**
     * Validates calendar invite fields if enabled.
     * Returns object with field errors.
     */
    const validateCalendarInviteLocal = (): Record<string, string> => {
        return validateCalendarInvite(calendarInvite, addCalendarInvite);
    }

    /**
     * Memoized summary of the selected receivers, which counts how many individual members and groups are selected.
     */
    const receiverSummary = useMemo(() => {
        let memberCount = 0;
        let groupCount = 0;
        let eventCount = 0;

        for (const r of selectedReceivers) {
            if (r.type === "member") {
                memberCount++;
            }
            if (r.type === "group") {
                groupCount++;
            }
            if (r.type === "event") {
                eventCount++;
            }
        }

        return {memberCount, groupCount, eventCount};
    }, [selectedReceivers]);

    /**
     * Memoized lists of member IDs and group IDs extracted from the selected receivers, which will be used when sending the email.
     */
    const {memberIds, groupIds, eventIds} = useMemo(() => {
        return selectedReceivers.reduce(
            (acc, r) => {
                if (!r.data.id) {
                    return acc;
                }
                if (r.type === "member") {
                    acc.memberIds.push(r.data.id);
                }
                if (r.type === "group") {
                    acc.groupIds.push(r.data.id);
                }
                if (r.type === "event") {
                    acc.eventIds.push(r.data.id);
                }

                return acc;
            },
            {memberIds: [] as string[], groupIds: [] as string[], eventIds: [] as string[]}
        );
    }, [selectedReceivers]);

    /**
     * Handler for form submission, which gathers the form data and calls the sendEmailMutation to send the email.
     */
    const handleSubmit = async () => {
        // Validate all fields
        const newSubjectError = validateSubject(subject);
        const newBodyError = validateBody();
        const calendarValidationErrors = validateCalendarInviteLocal();

        setSubjectError(newSubjectError);
        setBodyError(newBodyError);
        setCalendarErrors(calendarValidationErrors);

        // Check if there are any errors
        const hasErrors = [
            newSubjectError,
            newBodyError,
            replyToEmailError,
            Object.keys(calendarValidationErrors).length > 0
        ].some(Boolean);

        if (hasErrors) {
            return;
        }

        try {
            const defaultEmail = (currentUser as Record<string, unknown>)?.sub as string || "";
            const currentUserId = (currentUser as Record<string, unknown>)?.userId as string;

            const attachments: Attachment[] = await Promise.all(
                attachedFiles.map(async (file) => ({
                    filename: file.name,
                    contentType: file.type,
                    content: await fileToBase64(file),
                }))
            );

            const finalMemberIds = sendCopyToSelf && currentUserId
                ? [...memberIds, currentUserId]
                : memberIds;

            await sendEmailMutation.mutateAsync({
                data: {
                    receiver_members: finalMemberIds,
                    receiver_groups: groupIds,
                    receiver_events: eventIds,
                    reply_to_email: replyToEmail.trim() || defaultEmail,
                    subject: subject.trim(),
                    body: body.trim(),
                    calendar_invite: addCalendarInvite ? calendarInvite : undefined,
                    attachments,
                }
            });

            // Reset form
            setSelectedReceivers([]);
            setSubject("");
            setSubjectError("");
            setBody("");
            setBodyError("");
            editorRef?.commands.setContent('');
            setTimeout(() => setBodyError(""), 0);
            setReplyToEmail("");
            setReplyToEmailError("");
            setAttachedFiles([]);
            setAttachmentError(null);
            setSendCopyToSelf(true);
            setAddCalendarInvite(false);
            setCalendarInvite({
                title: "",
                description: "",
                location: "",
                startTime: "",
                endTime: "",
            });
            setCalendarErrors({});
            setSuccessMessage("Nachricht erfolgreich gesendet!");
        } catch (error) {
            setErrorMessage(getErrorMessage(error));
        }
    };

    const receiverText = useMemo(() => {
        const parts = [];
        if (receiverSummary.memberCount > 0) {
            parts.push(`${receiverSummary.memberCount} Mitglied${receiverSummary.memberCount > 1 ? "er" : ""}`);
        }
        if (receiverSummary.groupCount > 0) {
            parts.push(`${receiverSummary.groupCount} Gruppe${receiverSummary.groupCount > 1 ? "n" : ""}`);
        }
        if (receiverSummary.eventCount > 0) {
            parts.push(`${receiverSummary.eventCount} Event${receiverSummary.eventCount > 1 ? "s" : ""}`);
        }
        if (parts.length === 0) {
            return null;
        }
        return parts.join(", ") + " ausgewählt";
    }, [receiverSummary]);

    const getCalendarError = (field: string) => {
        return addCalendarInvite ? calendarErrors[field] : undefined;
    };

    const hasValidationErrors = useMemo(() => {
        if (subjectError) {
            return true;
        }
        if (bodyError) {
            return true;
        }
        if (replyToEmailError) {
            return true;
        }
        return Object.keys(calendarErrors).length > 0;
    }, [subjectError, bodyError, replyToEmailError, calendarErrors]);

    const hasRequiredContent = useMemo(() => {
        if (!subject.trim()) {
            return false;
        }
        if (!body.trim()) {
            return false;
        }
        return selectedReceivers.length !== 0;

    }, [subject, body, selectedReceivers]);

    // Determine if the send button should be disabled based on validation errors and required content
    const isButtonDisabled = useMemo(() => {
        if (sendEmailMutation.isPending) {
            return true;
        }
        if (hasValidationErrors) {
            return true;
        }
        return !hasRequiredContent;

    }, [sendEmailMutation.isPending, hasValidationErrors, hasRequiredContent]);

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
            <PageHeader
                title="Neue Nachricht verfassen"
                description="Senden Sie Mitteilungen an einzelne Mitglieder, ausgewählte Gruppen oder Events."
            />

            <Paper sx={{p: {xs: 2, md: 3}, borderRadius: 2}}>
                <Stack spacing={2.5}>
                    <Stack direction={{xs: "column", md: "row"}} spacing={2}>
                        <Box sx={{flex: 1}}>
                            <TextField
                                fullWidth
                                size="small"
                                label="Antwort-An (Reply-To)"
                                placeholder="Leer = Standard-Email des Benutzers"
                                type="text"
                                slotProps={{htmlInput: {inputMode: "email"}}}
                                value={replyToEmail}
                                onChange={(e) => {
                                    const nextValue = e.target.value;
                                    const trimmedValue = nextValue.trim();

                                    setReplyToEmail(nextValue);
                                    setReplyToEmailError(
                                        trimmedValue && !isValidEmail(trimmedValue)
                                            ? "Ungültige Email-Adresse"
                                            : ""
                                    );
                                }}
                                error={!!replyToEmailError}
                                helperText={replyToEmailError}
                            />
                        </Box>
                        <Box sx={{flex: 1}}>
                            <ReceiverSelector
                                value={selectedReceivers}
                                onChange={(newReceivers) => {
                                    setSelectedReceivers(newReceivers)
                                }}
                            />
                            {(receiverSummary.memberCount > 0 || receiverSummary.groupCount > 0 || receiverSummary.eventCount > 0) && (
                                <Typography variant="caption" color="text.secondary" sx={{mb: 0.5}}>
                                    {receiverText}
                                </Typography>
                            )}
                        </Box>
                    </Stack>
                    <FormControlLabel
                        control={
                            <Checkbox
                                checked={sendCopyToSelf}
                                onChange={(e) => setSendCopyToSelf(e.target.checked)}
                            />
                        }
                        label="E-Mail in CC an mich selbst senden"
                    />
                    <TextField
                        fullWidth
                        size="small"
                        label="Betreff"
                        placeholder="z. B. Tagesordnung der nächsten Generalversammlung"
                        value={subject}
                        onChange={(e) => {
                            setSubject(e.target.value);
                            setSubjectError(validateSubject(e.target.value));
                        }}
                        error={!!subjectError}
                        helperText={subjectError}
                    />

                    <Box>
                        <Typography variant="subtitle2" sx={{mb: 1}}>
                            Nachrichtentext
                        </Typography>
                        <Paper
                            variant="outlined"
                            sx={{
                                borderRadius: 2,
                                boxShadow: 1,
                                border: bodyError ? '1px solid #d32f2f' : undefined,
                            }}
                        >
                            <Stack direction="row" spacing={0.5} sx={{px: 1, py: 0.5}}>
                                <IconButton
                                    size="small"
                                    onClick={handleBold}
                                    sx={getToolbarStyles(editorState.isBold)}
                                >
                                    <FormatBoldIcon fontSize="small"/>
                                </IconButton>
                                <IconButton
                                    size="small"
                                    onClick={handleItalic}
                                    sx={getToolbarStyles(editorState.isItalic)}
                                >
                                    <FormatItalicIcon fontSize="small"/>
                                </IconButton>
                                <IconButton
                                    size="small"
                                    onClick={handleUnderline}
                                    sx={getToolbarStyles(editorState.isUnderline)}
                                >
                                    <FormatUnderlinedIcon fontSize="small"/>
                                </IconButton>
                                <IconButton
                                    size="small"
                                    aria-label="Bild einfügen"
                                    onClick={handleImage}
                                >
                                    <ImageIcon fontSize="small"/>
                                </IconButton>
                            </Stack>
                            <Divider/>
                            <Box className={"prose-editor"}>
                                <EditorContent editor={editorRef}/>
                            </Box>
                        </Paper>
                        {bodyError && (
                            <Typography variant="caption" color="error" sx={{mt: 0.5, display: "block"}}>
                                {bodyError}
                            </Typography>
                        )}
                    </Box>
                    <Box>
                        <Typography variant="subtitle2" sx={{mb: 1}}>
                            Kalendereintrag
                        </Typography>
                        <Paper variant="outlined" sx={{p: 1.5, borderRadius: 2}}>
                            <Stack spacing={1}>
                                <FormControlLabel
                                    control={
                                        <Checkbox
                                            checked={addCalendarInvite}
                                            onChange={(e) => setAddCalendarInvite(e.target.checked)}
                                        />
                                    }
                                    label="Kalendereintrag hinzufügen"
                                />
                                {addCalendarInvite && (<Stack direction={{xs: "column", sm: "row"}} spacing={1}
                                                              alignItems={{xs: "stretch", sm: "center"}}>
                                        <TextField
                                            size="small"
                                            label="Titel"
                                            value={calendarInvite.title}
                                            onChange={(e) => {
                                                setCalendarInvite({...calendarInvite, title: e.target.value});
                                                // Validate title on change
                                                setCalendarErrors((prev) => {
                                                    const errors = {...prev};
                                                    if (e.target.value.trim()) {
                                                        delete errors['title'];
                                                    } else {
                                                        errors['title'] = "Titel ist erforderlich";
                                                    }
                                                    return errors;
                                                });
                                            }}
                                            error={!!getCalendarError('title')}
                                            helperText={getCalendarError('title') || ""}
                                        />

                                        <TextField
                                            size="small"
                                            label="Beschreibung"
                                            value={calendarInvite.description}
                                            onChange={(e) => setCalendarInvite({
                                                ...calendarInvite,
                                                description: e.target.value
                                            })}
                                        />

                                        <LocalizationProvider
                                            dateAdapter={AdapterDayjs}
                                            adapterLocale="de"
                                            localeText={{
                                                cancelButtonLabel: "Abbrechen",
                                                okButtonLabel: "OK",
                                            }}>
                                            <DateTimePicker
                                                label="Beginnt am"
                                                ampm={false}
                                                value={calendarInvite.startTime ? dayjs(calendarInvite.startTime) : null}
                                                onChange={onTimeChange("startTime")}
                                                shouldDisableDate={(date) => {
                                                    return date.isBefore(dayjs().startOf('day'));
                                                }}
                                                slotProps={{
                                                    textField: {
                                                        size: "small",
                                                        sx: {minWidth: 0},
                                                        error: !!calendarErrors['startTime'] && addCalendarInvite,
                                                        helperText: calendarErrors['startTime'] && addCalendarInvite ? calendarErrors['startTime'] : ""
                                                    }
                                                }}
                                                sx={{minWidth: 0}}
                                            />
                                            <DateTimePicker
                                                label="Endet am"
                                                ampm={false}
                                                value={calendarInvite.endTime ? dayjs(calendarInvite.endTime) : null}
                                                onChange={onTimeChange("endTime")}
                                                shouldDisableDate={createShouldDisableEndDateFn(calendarInvite.startTime)}
                                                minDateTime={calendarInvite.startTime ? dayjs(calendarInvite.startTime) : undefined}
                                                slotProps={{
                                                    textField: {
                                                        size: "small",
                                                        sx: {minWidth: 0},
                                                        error: !!calendarErrors['endTime'] && addCalendarInvite,
                                                        helperText: calendarErrors['endTime'] && addCalendarInvite ? calendarErrors['endTime'] : ""
                                                    }
                                                }}
                                                sx={{minWidth: 0}}
                                            />
                                        </LocalizationProvider>

                                        <TextField
                                            size="small"
                                            label="Ort"
                                            value={calendarInvite.location}
                                            onChange={(e) => setCalendarInvite({
                                                ...calendarInvite,
                                                location: e.target.value
                                            })}
                                        />
                                    </Stack>
                                )}
                            </Stack>
                        </Paper>
                    </Box>

                    <Box>
                        <Typography variant="subtitle2" sx={{mb: 1}}>
                            Anhänge
                        </Typography>

                        {/* Hidden native input opened by the dropzone for the system file picker. */}
                        {/* onChange reuses drop validation and resets value so same-file reselect works. */}
                        <input
                            ref={fileInputRef}
                            type="file"
                            style={{display: "none"}}
                            accept={ATTACHMENT_ACCEPT}
                            onChange={handleFileInputChange}
                        />

                        <FileDropzone
                            fileInputRef={fileInputRef}
                            onFileDrop={handleFileDrop}
                            maintext={"Zum Hochladen klicken oder Datei hierher ziehen"}
                            subtext={"Maximal 15MB"}
                        />

                        <Typography variant="caption" color="text.secondary" sx={{display: "block", mt: 1}}>
                            Gesamtgrösse: {formatSize(totalAttachmentBytes)} / 10.00 MB
                        </Typography>
                        <Typography variant="caption" color="text.secondary" sx={{display: "block"}}>
                            Erlaubte Dateitypen: PNG, JPG, JPEG, PDF, DOC, DOCX, XLS, XLSX, PPT, PPTX, CSV, TXT, ZIP
                        </Typography>

                        {attachmentError && (
                            <Typography variant="caption" color="error" sx={{display: "block", mt: 0.5}}>
                                {attachmentError}
                            </Typography>
                        )}

                        {attachedFiles.length > 0 && (
                            <Stack direction="row" spacing={1} useFlexGap flexWrap="wrap" sx={{mt: 1.5}}>
                                {attachedFiles.map((file, index) => (
                                    <Chip
                                        key={`${file.name}-${file.lastModified}-${index}`}
                                        label={`${file.name} (${formatSize(file.size)})`}
                                        onDelete={() => handleRemoveAttachment(index)}
                                    />
                                ))}
                            </Stack>
                        )}
                    </Box>

                    <Stack direction="row" spacing={1} justifyContent="flex-end" sx={{pt: 1}}>
                        <Button
                            variant="contained"
                            endIcon={<SendIcon/>}
                            onClick={handleSubmit}
                            disabled={isButtonDisabled}
                        >
                            {sendEmailMutation.isPending ? "Wird gesendet..." : "Nachricht senden"}
                        </Button>
                    </Stack>
                </Stack>
            </Paper>
            <Dialog open={imageDialogOpen} fullWidth onClose={() => setImageDialogOpen(false)}>
                <DialogTitle>Bild einfügen</DialogTitle>
                <DialogContent>
                    <TextField
                        autoFocus
                        margin="dense"
                        label="Bild-URL (Link) eingeben"
                        type="url"
                        fullWidth={true}
                        variant="outlined"
                        value={imageUrl}
                        onChange={(e) => setImageUrl(e.target.value)}
                        onKeyDown={(e) => {
                            if (e.key === 'Enter') {
                                insertImage();
                            }
                        }}
                    />
                </DialogContent>
                <DialogActions>
                    <Button onClick={() => setImageDialogOpen(false)}>Abbrechen</Button>
                    <Button onClick={insertImage} variant="contained">Einfügen</Button>
                </DialogActions>
            </Dialog>

            <ZSnackbar
                open={!!successMessage}
                message={successMessage}
                onClose={() => setSuccessMessage(null)}
            />

            <ZSnackbar
                open={!!errorMessage}
                message={errorMessage}
                onClose={() => setErrorMessage(null)}
                autoHideDuration={null}
                severity="error"
            />

        </Box>
    );
}
