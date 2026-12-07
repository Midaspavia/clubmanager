import React, {useEffect, useMemo, useRef, useState} from 'react'
import type {Group, GroupMember, Member, MemberPage} from "@/api/model"
import {
    getGetGroupQueryKey,
    getListGroupsQueryKey,
    useCreateGroup,
    useSearchMembers,
    useUpdateGroup
} from "@/api/generated/mitgliederverwaltung"
import {hasFormDataChanges} from "@/utils/form"
import {useDialogForm} from "@/hooks/useDialogForm"
import {
    Alert,
    Box,
    Button,
    Dialog,
    DialogTitle,
    type SelectChangeEvent,
    TextField,
    Typography
} from '@mui/material';
import {useTheme} from "@mui/material/styles"
import {MuiColorInput} from 'mui-color-input'
import {useQueryClient} from "@tanstack/react-query";
import {MemberSelectionList} from "./MemberSelectionList";
import {DialogErrorAlert} from "@/components/DialogErrorAlert";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import { getMemberId } from "@/utils/member"

/**
 * Validation regex for shortname field: allows only letters and numbers, no special characters or spaces.
 */
const ALPHANUMERIC_REGEX = /^[a-zA-Z0-9äöüÄÖÜ]+$/u

/**
 * Form data type derived from group model, with all fields as strings.
 */
export type GroupFormData = ReturnType<typeof getInitialFormData>

/**
 * Utility function to convert Group data into form data format.
 * @param initialData Optional initial Group data to populate the form with.
 * @returns An object containing form data with all fields as strings.
 */
export const getInitialFormData = (initialData?: Partial<Group>) => ({
    name: initialData?.name || '',
    description: initialData?.description || '',
    members: initialData?.members ?? [],
    leader: initialData?.leader ?? [],
    shortName: initialData?.shortName || '',
    color: initialData?.color || ''
})


/**
 * Utility function to validate form data and return an object containing any validation errors.
 * @param formData The form data to validate.
 * @returns An object where keys are field names and values are error messages for fields that failed validation.
 */
export const validateForm = (formData: GroupFormData) => {
    const errors: Record<string, string> = {}

    const name = formData.name.trim()
    const shortName = formData.shortName.trim()

    const nameFields = [
        {key: 'name', value: name, label: 'Gruppenname'},
        {key: 'shortName', value: shortName, label: 'Kurzname'},
    ] as const

    for (const field of nameFields) {
        const nameError = getNameValidationError(field.key, field.value, field.label)
        if (nameError) {
            errors[field.key] = nameError
        }
    }

    return errors
}

/**
 * Constants for validation rules, such as minimum length for group name and maximum length for short name.
 */
const MIN_GROUPNAME_LENGTH = 5;
const MAX_GROUPSHORTNAME_LENGTH = 5;

/**
 * Utility function to validate name fields and return an error message if validation fails.
 * @param key The key of the field being validated (e.g., 'name' or 'shortName').
 * @param value The name value to validate.
 * @param label The label of the field (used in error messages).
 * @returns An error message if validation fails, or null if validation passes.
 */
const getNameValidationError = (key: string, value: string, label: string): string | null => {
    if (!value) {
        return `${label} ist erforderlich`
    }
    if (key === 'name' && value.length < MIN_GROUPNAME_LENGTH) {
        return `${label} muss mindestens ${MIN_GROUPNAME_LENGTH} Zeichen lang sein`
    }
    if (key === 'shortName' && value.length > MAX_GROUPSHORTNAME_LENGTH) {
        return `${label} darf maximal ${MAX_GROUPSHORTNAME_LENGTH} Zeichen lang sein`
    }
    if (key === 'shortName' && !ALPHANUMERIC_REGEX.test(value)) {
        return `${label} darf nur Buchstaben und Zahlen enthalten`
    }
    return null
}

/**
 * Component for creating or editing a group. Displays a dialog with a form for group details.
 * @param dialogTitle The title to display on the dialog.
 * @param mode Whether the dialog is in 'create' or 'edit' mode.
 * @param isOpen Whether the dialog is currently open.
 * @param onClose Callback function to call when the dialog is closed.
 * @param initialData Optional initial group data to populate the form with (used in edit mode).
 * @param id The id of the group being edited (required in edit mode).
 */
export interface GroupDialogProps {
    readonly dialogTitle: string;
    readonly mode: 'create' | 'edit';
    readonly isOpen?: boolean;
    readonly onClose?: () => void;
    readonly initialData?: Partial<Group>;
    readonly groupId?: string;
    readonly onSuccess?: (message: string) => void;
}

/**
 * GroupDialog component definition. Handles both creating and editing groups based on the provided mode.
 * Manages form state, validation, and API interactions for group creation and updates.
 * Displays success and error messages based on API responses and validation results.
 * @param props The props for the GroupDialog component.
 * @returns A JSX element representing the group dialog.
 */
export function GroupDialog(
    {
        dialogTitle,
        mode,
        isOpen = false,
        onClose,
        initialData,
        groupId,
        onSuccess
    }: GroupDialogProps) {

    /**
     * State and refs for managing form data, errors, and modal visibility.
     */
    const modalRef = useRef<HTMLDialogElement>(null)
    const initialFormData = useMemo(() => getInitialFormData(initialData), [initialData])

    /**
     * Mutations for creating and updating groups.
     */
    const createMutation = useCreateGroup()
    const updateMutation = useUpdateGroup()
    const queryClient = useQueryClient()

    /**
     * Custom hook for managing form state, errors, and input changes. Resets form state when the dialog is closed.
     */
    const {
        formData,
        setFormData,
        setFormErrors,
        setBackendErrors,
        handleInputChange: baseHandleInputChange,
        resetForm,
        displayError
    } = useDialogForm(initialFormData, mode === 'create' ? createMutation.reset : updateMutation.reset);

    /**
     * State for managing member search input and available members list for selection in the form.
    */
   const [memberSearch, setMemberSearch] = useState("");
   const [searchMemberError, setSearchMemberError] = useState<string | null>(null);

    /**
     * API hooks for searching members and listing members, used to populate the member selection in the form.
     */
    const {mutate: searchMembersMutate, data: searchMembersData, isPending: isSearchingMembers} = useSearchMembers({
        mutation: {
            onSuccess: () => {
                setSearchMemberError(null);
            },
            onError: (error) => {
                setSearchMemberError(getErrorMessage(error));
            }
        }
    });

    /**
     * Derived pending state for form submission, based on the current mode
     * and the corresponding mutation's pending state.
     */
    const isPending = mode === 'create' ? createMutation.isPending : updateMutation.isPending

    /**
     * Derived available members list from the search response.
     */
    const members = useMemo(() => (searchMembersData as MemberPage | null | undefined)?.content ?? [], [searchMembersData])

    // Memoized sets for selected leader IDs and current member IDs, used for sorting and display logic in the member selection list.
    const selectedLeaderIds = useMemo(() => new Set(formData.leader.filter(Boolean)), [formData.leader])

    // Memoized set of current member IDs for sorting logic in the member selection list.
    const currentMemberIds = useMemo(
        () => new Set(formData.members.map((member) => member.memberId).filter((memberId): memberId is string => Boolean(memberId))),
        [formData.members],
    )

    const sortedMembers = useMemo(() => {
        const byId = new Map<string, Member | GroupMember>()

        for (const member of formData.members) {
            if (member.memberId && !byId.has(member.memberId)) {
                byId.set(member.memberId, member)
            }
        }

        if(mode === 'create') {
            for (const member of members) {
                if (member.id && !byId.has(member.id)) {
                    byId.set(member.id, member)
                }
            }
        }

        return [...byId.values()].sort((a, b) => {
            const aId = getMemberId(a)
            const bId = getMemberId(b)
            const aIsLeader = selectedLeaderIds.has(aId)
            const bIsLeader = selectedLeaderIds.has(bId)
            const aIsCurrent = currentMemberIds.has(aId)
            const bIsCurrent = currentMemberIds.has(bId)

            if (aIsLeader !== bIsLeader) {
                return aIsLeader ? -1 : 1
            }

            if (aIsCurrent !== bIsCurrent) {
                return aIsCurrent ? -1 : 1
            }

            return `${a.firstName ?? ""} ${a.lastName ?? ""}`.localeCompare(`${b.firstName ?? ""} ${b.lastName ?? ""}`, "de")
        })
    }, [currentMemberIds, formData.members, members, selectedLeaderIds])

    /**
     * GroupDialog component for creating and editing groups. Displays a dialog with a form for group details,
     */
    const theme = useTheme()
    const colors = theme.customColors

    /**
     * Effect to open or close the modal based on the isOpen prop.
     */
    useEffect(() => {
        if (isOpen && modalRef.current) {
            modalRef.current.showModal()
        } else if (!isOpen && modalRef.current) {
            modalRef.current.close()
        }
    }, [isOpen])

    /**
     * Function to close the modal and reset form state. Also calls the onClose callback if provided.
     */
    const closeModal = () => {
        if (modalRef.current) {
            modalRef.current.close()
        }
        resetForm(initialFormData)
        onClose?.()
    }

    /**
     * Event handler for input changes in the form.
     * Updates form data state and clears any existing errors for the changed field.
     */
    const handleInputChange = (
        event: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement> | SelectChangeEvent
    ) => {
        const fieldName = event.target.name as keyof GroupFormData

        // Special handling for member search input, as it updates a separate state and triggers member search
        if (fieldName === 'members') {
            setMemberSearch(event.target.value)
            return
        }
        baseHandleInputChange(event)
    }

    /**
     * Event handler for form submission.
     * Validates form data, and if valid, calls the appropriate mutation to create or update the group.
     * Handles success and error cases for the API calls.
     */
    const handleSubmit: React.SubmitEventHandler<HTMLFormElement> = e => {
        e.preventDefault()

        // Validate form
        const errors = validateForm(formData)
        setFormErrors(errors)
        setBackendErrors([])

        if (Object.keys(errors).length > 0) {
            return
        }

        /**
         * Represents a list of group members with a flag indicating if they are group leaders.
         *
         * Combines and processes data from an input group structure (`formData`) to determine
         * the leadership status of each member. Members from `formData.members` are included
         * with their `isGroupLeader` flag set based on whether their `memberId` exists in
         * the `formData.leader` array. Additionally, any `leaderId` from `formData.leader`
         * that is not present in `formData.members` is added as a standalone group member
         * with the `isGroupLeader` flag set to `true`.
         *
         */
        const membersWithLeaderStatus: GroupMember[] = [
            ...formData.members.map(m => ({
                ...m,
                isGroupLeader: !!m.memberId && formData.leader.includes(m.memberId)
            })),
            ...formData.leader
                .filter(leaderId => !formData.members.some(m => m.memberId === leaderId))
                .map(leaderId => ({
                    memberId: leaderId,
                    isGroupLeader: true
                }))
        ];

        const group: Group = {
            name: formData.name.trim(),
            description: formData.description.trim(),
            members: membersWithLeaderStatus,
            leader: formData.leader,
            shortName: formData.shortName.trim(),
            color: formData.color.trim() || "#FFFFFF"
        }

        if (mode === 'create') {
            createMutation.mutate(
                {data: group},
                {
                    onSuccess: () => {
                        void queryClient.invalidateQueries({queryKey: getListGroupsQueryKey()})
                        onSuccess?.('Gruppe erstellt: ' + formData.name)
                        setFormData(getInitialFormData())
                        closeModal()
                    },
                    onError: (error) => {
                        setBackendErrors([getErrorMessage(error)])
                    }
                }
            )
        } else {
            if (!groupId) {
                setBackendErrors(['Gruppen-ID fehlt für Bearbeitung'])
                return
            }
            updateMutation.mutate(
                {id: groupId, data: group},
                {
                    onSuccess: () => {
                        void queryClient.invalidateQueries({queryKey: getListGroupsQueryKey()})
                        void queryClient.invalidateQueries({queryKey: getGetGroupQueryKey(groupId)})
                        onSuccess?.('Gruppe aktualisiert: ' + formData.name)
                        closeModal()
                    },
                    onError: (error) => {
                        setBackendErrors([getErrorMessage(error)])
                    }
                }
            )
        }
    }

    const isEditSubmitDisabled = mode === 'edit' && !hasFormDataChanges(formData, initialFormData)

    const TEXT_SECONDARY = "text.secondary";

    const sectionLabelSx = {
        color: TEXT_SECONDARY,
        fontWeight: 600,
        textTransform: "uppercase",
        letterSpacing: 0.8,
        mb: 1,
        display: "block",
    }

    const handleToggleLeader = (member: GroupMember | Member) => {
        let leaderId: string | null = null;

        if ("id" in member && member.id) {
            leaderId = member.id;
        } else if ("memberId" in member && member.memberId) {
            leaderId = member.memberId;
        }

        if (!leaderId) {
            return;
        }

        setFormData((prev) => ({
            ...prev,
            leader: prev.leader.includes(leaderId)
                ? prev.leader.filter((currentLeaderId) => currentLeaderId !== leaderId)
                : [...prev.leader, leaderId],
        }))
    }

    return (
        <Dialog open={isOpen} onClose={closeModal} maxWidth="md" fullWidth
                sx={{
                    "& .MuiDialog-paper": {
                        p: 0,
                        borderRadius: 2,
                        width: "min(920px, 94vw)",
                        maxHeight: "90vh",
                        display: "flex",
                        flexDirection: "column"
                    }
                }}>
            <Box sx={{background: colors.cardForeground, px: 3, py: 2, flexShrink: 0}}>
                <DialogTitle sx={{p: 0, color: colors.cardBackground}}>
                    {dialogTitle}
                </DialogTitle>
            </Box>

            <form onSubmit={handleSubmit} noValidate style={{display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0}}>
                <Box sx={{
                    px: 3,
                    py: 3,
                    display: "flex",
                    flexDirection: "column",
                    gap: 2.5,
                    overflowY: "auto",
                    flex: 1,
                    minHeight: 0
                }}>

                    <DialogErrorAlert message={displayError} />

                    {searchMemberError && (
                        <Alert severity="error" onClose={() => setSearchMemberError(null)}>
                            {searchMemberError}
                        </Alert>
                    )}

                    <Box>
                        <Typography variant="caption" sx={sectionLabelSx}>
                            Gruppeninformationen
                        </Typography>

                        <Box sx={{display: "grid", gridTemplateColumns: "1fr auto", gap: 1.5}}>
                            <TextField
                                label="Gruppenname"
                                name="name"
                                value={formData.name}
                                onChange={handleInputChange}
                                required
                                fullWidth
                                size="small"
                            />
                            <TextField
                                label="Gruppenkürzel"
                                name="shortName"
                                value={formData.shortName}
                                onChange={handleInputChange}
                                required
                                size="small"
                                sx={{width: 150}}
                            />
                        </Box>
                    </Box>

                    <TextField
                        label="Beschreibung"
                        name="description"
                        value={formData.description}
                        onChange={handleInputChange}
                        multiline
                        rows={3}
                        size="small"
                        placeholder="Eine kurze Beschreibung der Gruppe"
                    />

                    <Box sx={{px: 1.5, pt: 1.25, pb: 1.25}}>
                        <Box sx={{display: "flex", alignItems: "center", gap: 1, mb: 0.75, px: 0.5}}>
                            <Typography variant="caption"
                                        sx={{fontWeight: 600, color: TEXT_SECONDARY, letterSpacing: 0.8}}>
                                Gruppenleiter/in
                            </Typography>
                        </Box>

                        {/* Only search member in backend when creating a new group. When editing only search in group (frontend) */}
                        <MemberSelectionList
                            searchString={memberSearch}
                            onSearchChange={setMemberSearch}
                            searchMutate={(mode === 'create' ? searchMembersMutate: () => Promise.resolve())}
                            members={sortedMembers}
                            selectedMemberIds={selectedLeaderIds}
                            onToggle={handleToggleLeader}
                            isLoading={isSearchingMembers}
                            emptyText="Keine passenden Gruppenleiter gefunden."
                            height={220}
                            groupId={(mode === 'edit') ? groupId : undefined}
                        />
                    </Box>

                    <Box>
                        <Typography variant="caption" sx={sectionLabelSx}>
                            Gruppenfarbe
                        </Typography>

                        <MuiColorInput
                            format="hex"
                            isAlphaHidden={true}
                            fallbackValue={"#FFFFFF"}
                            value={formData.color || "#FFFFFF"}
                            onChange={(newColor: string) =>
                                setFormData((prev) => ({
                                    ...prev,
                                    color: newColor,
                                }))
                            }
                            sx={{width: 120}}
                        />
                    </Box>
                </Box>

                <Box
                    sx={{
                        px: 3,
                        py: 1.5,
                        borderTop: `1px solid ${colors.border}`,
                        backgroundColor: colors.cardBackground,
                        display: "flex",
                        gap: 1.5,
                        flexShrink: 0,
                    }}
                >
                    <Button type="submit" disabled={isPending || isEditSubmitDisabled} variant="contained">
                        {mode === "create" ? "Gruppe erstellen" : "Änderungen speichern"}
                    </Button>
                    <Button type="button" onClick={closeModal} variant="outlined">
                        Abbrechen
                    </Button>
                </Box>
            </form>
        </Dialog>
    )
}
