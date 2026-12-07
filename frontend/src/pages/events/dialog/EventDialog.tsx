import {useMemo, useState} from "react";
import type {EventDetail, EventWrite, GroupShort, Member} from "@/api/model";
import {EventType} from "@/api/model";
import {hasFormDataChanges} from "@/utils/form";
import {useDialogForm} from "@/hooks/useDialogForm";
import {DialogErrorAlert} from "@/components/DialogErrorAlert";
import {Box, Button, Dialog, DialogTitle, Stack, TextField, Typography} from "@mui/material";
import type {Theme} from "@mui/material/styles";
import {useCreateEvent, useUpdateEvent} from "@/api/generated/mitgliederverwaltung.ts";
import {useUserContext} from "@/context/UserContext";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import {validateForm} from "../eventValidation";
import type {EventFormData} from "../types";
import {EventBasicFields} from "./EventBasicFields";
import {EventDateTimeFields} from "./EventDateTimeFields";
import {EventLocationFields} from "./EventLocationFields";
import {EventInviteSection} from "./EventInviteSection";
import dayjs from "dayjs";
import "dayjs/locale/de";

dayjs.locale("de");

const sectionLabelSx = (theme: Theme) => ({
    color: theme.customColors.mutedForeground,
    fontWeight: 600,
    textTransform: "uppercase" as const,
    letterSpacing: 0.8,
    mb: 1,
    display: "block",
});

const getInitialFormData = (initialData?: EventDetail & Partial<EventWrite>): EventFormData => {
    const groupIds = (initialData as EventDetail)?.invitedGroups?.length
        ? (initialData as EventDetail).invitedGroups?.map(g => g.id).filter((id): id is string => id !== undefined)
        : initialData?.invitedGroupIds || [];

    const memberIds = (initialData as EventDetail)?.participants?.length
        ? (initialData as EventDetail).participants?.map(p => p.memberId).filter((id): id is string => id !== undefined)
        : initialData?.invitedMemberIds || [];

    return {
        name: initialData?.name || "",
        description: initialData?.description || "",
        type: initialData?.type || "",
        date: initialData?.date || "",
        startTime: initialData?.startTime || "",
        endTime: initialData?.endTime || "",
        assemblyTime: initialData?.assemblyTime || "",
        location: {
            name: initialData?.location?.name || "",
            street: initialData?.location?.street || "",
            city: initialData?.location?.city || "",
            postcode: initialData?.location?.postcode || "",
            country: initialData?.location?.country || "",
        },
        registrationDeadline: initialData?.registrationDeadline || "",
        invitedGroupIds: groupIds || [],
        invitedMemberIds: memberIds || [],
        organiserId: initialData?.organiserId || "",
        material: initialData?.material || "",
        misc: initialData?.misc || "",
    };
};

const mapInitialGroups = (data?: EventDetail): GroupShort[] =>
    (data?.invitedGroups ?? []).map(g => ({id: g.id, name: g.name, shortName: g.shortName, color: g.color}));

const mapInitialMembers = (data?: EventDetail): Member[] =>
    (data?.participants ?? []).map(p => ({
        id: p.memberId,
        firstName: p.firstName ?? "",
        lastName: p.lastName ?? "",
        email: p.email ?? "",
        phone: p.phone,
    }));

const mapInitialOrganizer = (data?: EventDetail & Partial<EventWrite>): Member | null => {
    if (!data?.responsibleContact) {
        return null;
    }
    return {
        id: data.organiserId,
        firstName: data.responsibleContact.firstName ?? "",
        lastName: data.responsibleContact.lastName ?? "",
        email: data.responsibleContact.email ?? "",
    };
};

export interface EventDialogProps {
    readonly dialogTitle: string;
    readonly mode: "create" | "edit";
    readonly isOpen?: boolean;
    readonly onClose?: () => void;
    readonly initialData?: EventDetail & Partial<EventWrite>;
    readonly eventId?: string;
    readonly onSuccess?: (message: string) => void;
    readonly onRefetch?: () => void;
    readonly onRefetchList?: () => void;
}

export function EventDialog({
    dialogTitle,
    mode,
    isOpen = false,
    onClose,
    initialData,
    eventId,
    onSuccess,
    onRefetch,
    onRefetchList,
}: EventDialogProps) {
    const {currentUser} = useUserContext();
    const initialFormData = useMemo(() => getInitialFormData(initialData), [initialData]);
    const [isPending, setIsPending] = useState(false);

    const {
        formData,
        setFormData,
        setFormErrors,
        setBackendErrors,
        handleInputChange,
        resetForm,
        formErrors,
        backendErrors,
    } = useDialogForm(initialFormData, () => {});

    const closeModal = () => {
        resetForm(initialFormData);
        setIsPending(false);
        setBackendErrors([]);
        onClose?.();
    };

    const {mutate: createEvent} = useCreateEvent({
        mutation: {
            onSuccess: () => {
                onRefetchList?.();
                onSuccess?.("Event erstellt: " + formData.name);
                setFormData(getInitialFormData());
                setIsPending(false);
                closeModal();
            },
            onError: (error: unknown) => {
                setBackendErrors([getErrorMessage(error)]);
                setIsPending(false);
            },
        },
    });

    const {mutate: updateEvent} = useUpdateEvent({
        mutation: {
            onSuccess: () => {
                onRefetchList?.();
                onRefetch?.();
                onSuccess?.("Event aktualisiert: " + formData.name);
                setFormData(getInitialFormData());
                setIsPending(false);
                closeModal();
            },
            onError: (error: unknown) => {
                setBackendErrors([getErrorMessage(error)]);
                setIsPending(false);
            },
        },
    });

    const handleSubmit = async (e: {preventDefault: () => void}) => {
        e.preventDefault();
        const errors = validateForm(formData);
        setFormErrors(errors);
        setBackendErrors([]);
        if (Object.keys(errors).length > 0) {
            return;
        }

        setIsPending(true);
        try {
            const eventData: EventWrite = {
                name: formData.name.trim(),
                description: formData.description.trim() || "",
                type: formData.type as EventType || undefined,
                date: formData.date,
                startTime: formData.startTime,
                endTime: formData.endTime || undefined,
                assemblyTime: formData.assemblyTime || undefined,
                location: {
                    name: formData.location.name || undefined,
                    street: formData.location.street || undefined,
                    city: formData.location.city || undefined,
                    postcode: formData.location.postcode || undefined,
                    country: formData.location.country || undefined,
                },
                registrationDeadline: formData.registrationDeadline || undefined,
                invitedGroupIds: formData.invitedGroupIds.length > 0 ? formData.invitedGroupIds : undefined,
                invitedMemberIds: formData.invitedMemberIds.length > 0 ? formData.invitedMemberIds : undefined,
                organiserId: formData.organiserId || currentUser?.userId?.toString() || "",
                material: formData.material.trim() || "",
                misc: formData.misc.trim() || "",
            };

            if (mode === "create") {
                createEvent({data: eventData});
            } else {
                if (!eventId) {
                    setBackendErrors(["Event-ID fehlt für Bearbeitung"]);
                    setIsPending(false);
                    return;
                }
                updateEvent({id: eventId, data: eventData});
            }
        } catch (error: unknown) {
            setBackendErrors([getErrorMessage(error)]);
            setIsPending(false);
        }
    };

    const isEditSubmitDisabled = mode === "edit" && !hasFormDataChanges(formData, initialFormData);

    return (
        <Dialog
            open={isOpen}
            onClose={closeModal}
            maxWidth="md"
            fullWidth
            sx={{"& .MuiDialog-paper": {p: 0, borderRadius: 2, width: "min(750px, 94vw)", maxHeight: "90vh", display: "flex", flexDirection: "column"}}}
        >
            <Box sx={(theme) => ({background: theme.customColors.cardForeground, px: 3, py: 2, flexShrink: 0})}>
                <DialogTitle sx={(theme) => ({p: 0, color: theme.customColors.cardBackground})}>{dialogTitle}</DialogTitle>
            </Box>

            <form onSubmit={handleSubmit} noValidate style={{display: "flex", flexDirection: "column", flex: 1, minHeight: 0}}>
                <Box sx={{px: 3, py: 3, display: "flex", flexDirection: "column", gap: 2.5, overflowY: "auto", flex: 1, minHeight: 0}}>
                    <DialogErrorAlert title="Fehler beim Speichern:" errors={backendErrors}/>

                    <EventBasicFields
                        key={`basic-${String(isOpen)}`}
                        formData={formData}
                        formErrors={formErrors}
                        initialOrganizer={mapInitialOrganizer(initialData)}
                        isOpen={isOpen}
                        onInputChange={handleInputChange}
                        onTypeChange={(value) => setFormData(prev => ({...prev, type: value}))}
                        onOrganizerChange={(_member, memberId) =>
                            setFormData(prev => ({...prev, organiserId: memberId}))
                        }
                        onOrganizerError={(error) => setBackendErrors([getErrorMessage(error)])}
                    />

                    <EventDateTimeFields
                        formData={formData}
                        formErrors={formErrors}
                        setFormData={setFormData}
                    />

                    <EventLocationFields
                        location={formData.location}
                        formErrors={formErrors}
                        setFormData={setFormData}
                    />

                    <EventInviteSection
                        key={`invite-${String(isOpen)}`}
                        initialGroupIds={formData.invitedGroupIds}
                        initialGroups={mapInitialGroups(initialData)}
                        initialMembers={mapInitialMembers(initialData)}
                        formErrors={formErrors}
                        isOpen={isOpen}
                        onGroupIdsChange={(ids) => setFormData(prev => ({...prev, invitedGroupIds: ids}))}
                        onMemberIdsChange={(ids) => setFormData(prev => ({...prev, invitedMemberIds: ids}))}
                    />

                    <Box>
                        <Typography variant="caption" sx={sectionLabelSx}>
                            Zusätzliche Informationen
                        </Typography>
                        <Stack spacing={1.5}>
                            <TextField
                                label="Material"
                                name="material"
                                value={formData.material}
                                onChange={handleInputChange}
                                fullWidth
                                size="small"
                                multiline
                                rows={2}
                                error={!!formErrors["material"]}
                                helperText={formErrors["material"]}
                            />
                            <TextField
                                label="Diverses"
                                name="misc"
                                value={formData.misc}
                                onChange={handleInputChange}
                                fullWidth
                                size="small"
                                multiline
                                rows={2}
                                error={!!formErrors["misc"]}
                                helperText={formErrors["misc"]}
                            />
                        </Stack>
                    </Box>
                </Box>

                <Box sx={(theme) => ({px: 3, py: 1.5, borderTop: `1px solid ${theme.customColors.border}`, backgroundColor: theme.customColors.cardBackground, display: "flex", gap: 1.5, flexShrink: 0})}>
                    <Button
                        variant="contained"
                        type="submit"
                        disabled={isPending || (mode === "edit" && isEditSubmitDisabled)}
                    >
                        {isPending ? "Wird gespeichert..." : mode === "create" ? "Event erstellen" : "Änderungen speichern"}
                    </Button>
                    <Button type="button" onClick={() => { setIsPending(false); closeModal(); }} variant="outlined">
                        Abbrechen
                    </Button>
                </Box>
            </form>
        </Dialog>
    );
}
