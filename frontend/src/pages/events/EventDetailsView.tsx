import AccessTimeOutlinedIcon from '@mui/icons-material/AccessTimeOutlined';
import ArrowBackRoundedIcon from "@mui/icons-material/ArrowBackRounded";
import CalendarTodayOutlinedIcon from "@mui/icons-material/CalendarTodayOutlined";
import CheckCircleOutlineIcon from "@mui/icons-material/CheckCircleOutline";
import EmojiEventsOutlinedIcon from "@mui/icons-material/EmojiEventsOutlined";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import GroupOutlinedIcon from "@mui/icons-material/GroupOutlined";
import GroupsOutlinedIcon from '@mui/icons-material/GroupsOutlined';
import HighlightOffIcon from "@mui/icons-material/HighlightOff";
import InfoOutlinedIcon from "@mui/icons-material/InfoOutlined";
import LightbulbOutlinedIcon from "@mui/icons-material/LightbulbOutlined";
import LocationOnOutlinedIcon from "@mui/icons-material/LocationOnOutlined";
import MailOutlineIcon from "@mui/icons-material/MailOutline";
import RadioButtonUncheckedIcon from "@mui/icons-material/RadioButtonUnchecked";
import StarIcon from "@mui/icons-material/Star";
import ShoppingBagOutlinedIcon from '@mui/icons-material/ShoppingBagOutlined';
import {alpha} from "@mui/material/styles";
import {
    Box,
    Button,
    Chip,
    CircularProgress,
    MenuItem,
    Select,
    Stack,
    ToggleButton,
    ToggleButtonGroup,
    Typography,
} from "@mui/material";
import type {EventDetail, EventParticipant, ParticipationStatus} from "@/api/model";
import {colors} from "@/theme";
import {GroupChipList} from "@/components/GroupChip";
import {useCallback, useMemo, useState} from "react";
import type {ColumnDef} from "@tanstack/react-table";
import {TableWithPagination} from "@/components/TableWithPagination";
import {EventDialog} from "@/pages/events/dialog/EventDialog";
import {GoogleMapsLocationPreview} from "@/components/GoogleMapsLocationPreview";
import {formatDate, formatTime} from "@/utils/date_time.ts";
import {
    ACCEPTED_TOGGLE_SX,
    DECLINED_TOGGLE_SX,
    MAX_VISIBLE_GROUPS,
    SPACE_BETWEEN,
    SUCCESS_COLOR,
    BG_COLOR,
} from "./eventStyles";
import { useUserContext } from "@/context/UserContext";
import { getParticipationState } from "./participationUtils";
import {getEventTypeTranslation} from "@/utils/eventTypeTranslations.ts";
import { useSetEventParticipation } from "@/api/generated/mitgliederverwaltung";
import { updateEventParticipation } from "./eventParticipation";
import ZSnackbar from "@/components/ZSnackbar.tsx";
import EventErrorPage from "@/pages/events/EventErrorPage.tsx";
import type { EventResponse } from "./types";

// Check if the current user is the organizer of the event
function isOrganizerForEvent(currentUserEmail: string, eventOrganizerEmail: string): boolean {
    return currentUserEmail === eventOrganizerEmail;
}

function StatusChip({status}: { status: ParticipationStatus }) {
    if (status === "accepted") {
        return <Chip size="small" label="Zusage" sx={{bgcolor: alpha("#2e7d32", 0.2), color: SUCCESS_COLOR}}/>;
    }

    if (status === "declined") {
        return <Chip size="small" label="Absage"
                     sx={{bgcolor: alpha(colors.destructive, 0.18), color: colors.destructive}}/>;
    }

    return <Chip size="small" label="Offen" sx={{bgcolor: alpha(colors.muted, 0.2), color: colors.mutedForeground}}/>;
}

function createParticipantColumns(
    responsibleContactEmail: string,
    canEditStatus: boolean,
    onStatusChange: (participant: EventParticipant, status: ParticipationStatus) => void,
    isRegistrationClosed: boolean,
): ColumnDef<EventParticipant>[] {
    return [
        {
            id: "firstName",
            header: "Vorname",
            cell: ({row}) => <Typography variant="body2">{row.original.firstName ?? "-"}</Typography>,
        },
        {
            id: "lastName",
            header: "Nachname",
            cell: ({row}) => (
                <Box sx={{display: "flex", alignItems: "center", gap: 0.5}}>
                    <Typography variant="body2">{row.original.lastName ?? "-"}</Typography>
                    {row.original.email?.trim().toLowerCase() === responsibleContactEmail && (
                        <StarIcon sx={{fontSize: 16, color: colors.organizerIcon, flexShrink: 0}}/>
                    )}
                </Box>
            ),
        },
        {
            id: "email",
            header: "Email",
            cell: ({row}) => <Typography variant="body2">{row.original.email ?? "-"}</Typography>,
        },
        {
            id: "phone",
            header: "Telefon",
            cell: ({row}) => <Typography variant="body2">{row.original.phone ?? "-"}</Typography>,
        },
        {
            id: "status",
            header: "Status",
            cell: ({row}) => {
                const status = row.original.status ?? "open";

                if (!canEditStatus) {
                    return <StatusChip status={status}/>;
                }

                return (
                    <Select
                        size="small"
                        value={status}
                        onClick={(event) => event.stopPropagation()}
                        onChange={(event) => {
                            const nextStatus = event.target.value as ParticipationStatus;
                            if (nextStatus !== status) {
                                onStatusChange(row.original, nextStatus);
                            }
                        }}
                        renderValue={(selected) => (
                            <StatusChip status={selected as ParticipationStatus}/>
                        )}
                        disabled={isRegistrationClosed}
                        sx={{
                            minWidth: 110,
                            "& .MuiSelect-select": {padding: 0, display: "flex", alignItems: "center"},
                            "& .MuiOutlinedInput-notchedOutline": {border: "none"},
                            "& .MuiSelect-icon": {right: 2},
                        }}
                    >
                        <MenuItem value="accepted">
                            <StatusChip status="accepted"/>
                        </MenuItem>
                        <MenuItem value="declined">
                            <StatusChip status="declined"/>
                        </MenuItem>
                        <MenuItem value="open">
                            <StatusChip status="open"/>
                        </MenuItem>
                    </Select>
                );
            },
        },
    ];
}

type EventDetailsViewProps = {
    eventDetail?: EventDetail;
    isLoading?: boolean;
    error?: string | null;
    response?: EventResponse;
    onResponseChange: (value: EventResponse) => void;
    onBack: () => void;
    onRefetch?: () => void;
    onRefetchList?: () => void;
};

export default function EventDetailsView(
    {
        eventDetail,
        isLoading,
        error,
        response,
        onResponseChange,
        onBack,
        onRefetch,
        onRefetchList,
    }: Readonly<EventDetailsViewProps>) {
    const DELAY_IN_MILLIS_TILL_REDIRECT = 200;

    const [isEditDialogOpen, setIsEditDialogOpen] = useState(false);
    const [participantPage, setParticipantPage] = useState(0);
    const [participantPageSize, setParticipantPageSize] = useState(10);
    const {mutateAsync: setEventParticipationAsync} = useSetEventParticipation();

    // If the response update is currently being processed, we also disable the buttons to prevent multiple clicks.
    const { isParticipationDisabled, isRegistrationClosed } = getParticipationState({
        registrationDeadline: eventDetail?.registrationDeadline,
        participationStatus: eventDetail?.myParticipation,
    });
    const [successMessage, setSuccessMessage] = useState<string | null>(null)

    const {isAdmin, currentUser} = useUserContext();

    const currentUserEmail = (currentUser?.sub ?? "").trim().toLowerCase();
    const eventOrganizerEmail = (eventDetail?.responsibleContact?.email ?? "").trim().toLowerCase();

    const isOrganizer = isOrganizerForEvent(currentUserEmail, eventOrganizerEmail);
    const canManageEvent = isAdmin || isOrganizer;

    const handleParticipantStatusChange = useCallback(async (
        participant: EventParticipant,
        status: ParticipationStatus,
    ) => {
        if (!eventDetail?.id || !participant.memberId) {
            return;
        }

        const memberId = participant.memberId;

        await updateEventParticipation({
            memberId,
            status,
            setEventParticipationAsync,
            eventId: eventDetail.id,
            refetches: [onRefetch, onRefetchList],
        });
    }, [eventDetail?.id, onRefetch, onRefetchList, setEventParticipationAsync]);

    // Memoized columns for the participants table, which depend on the event organizer's email, permissions to edit status, and the status change handler.
    const participantColumns = useMemo(
        () => createParticipantColumns(
            eventOrganizerEmail,
            canManageEvent,
            handleParticipantStatusChange,
            isRegistrationClosed,
        ),
        [eventOrganizerEmail, canManageEvent, handleParticipantStatusChange, isRegistrationClosed],
    );

    const sortedParticipants = useMemo(() => {
        const participants = eventDetail?.participants ?? [];
        return [...participants].sort((a, b) =>
            (b.email?.trim().toLowerCase() === eventOrganizerEmail ? 1 : 0) -
            (a.email?.trim().toLowerCase() === eventOrganizerEmail ? 1 : 0)
        );
    }, [eventDetail?.participants, eventOrganizerEmail]);

    const formattedEventDate = formatDate(eventDetail?.date);
    const formattedRegistrationDeadline = formatDate(eventDetail?.registrationDeadline);
    const formattedStartTime = formatTime(eventDetail?.startTime);
    const formattedEndTime = formatTime(eventDetail?.endTime);
    const formattedAssemblyTime = formatTime(eventDetail?.assemblyTime);

    if (isLoading) {
        return (
            <Box sx={{display: 'flex', justifyContent: 'center', py: 4}}>
                <CircularProgress/>
            </Box>
        );
    }

    // Check if there's an error loading the event detail (e.g., permission denied from backend)
    if (error) {
        // Redirect to events table after a short delay
        setTimeout(() => {
            onBack();
        }, DELAY_IN_MILLIS_TILL_REDIRECT);

        return (
            <Box sx={{display: 'flex', justifyContent: 'center', py: 4}}>
                <CircularProgress/>
            </Box>
        );
    }

    if (!eventDetail) {
        return (<EventErrorPage onBack={onBack}/>);
    }



    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 2.5}}>
            <Box sx={{display: "flex", alignItems: "center", gap: 1, justifyContent: "space-between"}}>
                <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
                    <Button variant="text" startIcon={<ArrowBackRoundedIcon/>} onClick={onBack}>
                        Zurück
                    </Button>
                    <EmojiEventsOutlinedIcon sx={{fontSize: 18, color: colors.primary}}/>
                    <Typography variant="h6" sx={{fontWeight: 700}}>Event Details</Typography>
                </Box>
                {canManageEvent && (
                    <Button
                        variant="outlined"
                        startIcon={<EditOutlinedIcon/>}
                        onClick={() => setIsEditDialogOpen(true)}
                    >
                        Bearbeiten
                    </Button>
                )}
            </Box>

            <Box
                sx={{
                    display: "grid",
                    gridTemplateColumns: {xs: "1fr", lg: "2fr minmax(280px, 360px)"},
                    gap: 2,
                }}
            >
                <Stack spacing={2}>
                    <Box sx={{p: 3, border: `1px solid ${colors.border}`, borderRadius: 2, bgcolor: BG_COLOR}}>
                        <Typography variant="h4" sx={{fontWeight: 800, mb: 1}}>
                            {eventDetail.name}
                        </Typography>
                        <Typography variant="body1" sx={{color: colors.mutedForeground, maxWidth: "95%"}}>
                            {eventDetail.description}
                        </Typography>
                    </Box>

                    <Box sx={{
                        border: `1px solid ${colors.border}`,
                        borderRadius: 2,
                        overflow: "hidden",
                        bgcolor: BG_COLOR
                    }}>
                        <Box sx={{px: 2.5, py: 1.5, borderBottom: `1px solid ${colors.border}`}}>
                            <Stack direction="row" spacing={1} alignItems="center">
                                <InfoOutlinedIcon sx={{fontSize: 18, color: colors.primary}}/>
                                <Typography variant="subtitle2" sx={{fontWeight: 700, fontSize: 16}}>Wichtige
                                    Informationen</Typography>
                            </Stack>
                        </Box>

                        <Box
                            sx={{
                                display: "grid",
                                gridTemplateColumns: {xs: "1fr", md: "1fr 1fr"},
                                borderBottom: `1px solid ${colors.border}`,
                            }}
                        >
                            <Stack spacing={1} sx={{p: 2.5}}>
                                <Typography variant="caption"
                                            sx={{
                                                textTransform: "uppercase",
                                                fontSize: 14,
                                                color: colors.mutedForeground
                                            }}>
                                    Event-Typ
                                </Typography>
                                <Typography variant="body1" sx={{fontWeight: 600}}>{getEventTypeTranslation(eventDetail.type ?? "")}</Typography>
                            </Stack>
                            <Stack spacing={1} sx={{p: 2.5, borderLeft: {md: `1px solid ${colors.border}`}}}>
                                <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
                                    <GroupsOutlinedIcon sx={{fontSize: 18, color: colors.mutedForeground}}/>
                                    <Typography variant="caption"
                                                sx={{
                                                    textTransform: "uppercase",
                                                    fontSize: 14,
                                                    color: colors.mutedForeground
                                                }}>
                                        Eingeladene Gruppen
                                    </Typography>
                                </Box>
                                <GroupChipList
                                    groups={(eventDetail.invitedGroups ?? []).map((g) => ({
                                        key: g.id ?? g.name ?? "",
                                        label: g.name ?? "",
                                        color: g.color,
                                    }))}
                                    maxVisible={MAX_VISIBLE_GROUPS}
                                />
                            </Stack>
                        </Box>

                        <Box
                            sx={{
                                display: "grid",
                                gridTemplateColumns: {xs: "1fr", md: "1fr 1fr"},
                                borderBottom: `1px solid ${colors.border}`,
                            }}
                        >
                            <Stack direction="row" spacing={1.25} sx={{p: 2.5}}>
                                <Stack spacing={0.5}>
                                    <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
                                        <CalendarTodayOutlinedIcon
                                            sx={{fontSize: 18, color: colors.mutedForeground}}/>
                                        <Typography variant="caption"
                                                    sx={{
                                                        textTransform: "uppercase",
                                                        fontSize: 14,
                                                        color: colors.mutedForeground
                                                    }}>
                                            Datum
                                        </Typography>
                                    </Box>
                                    <Typography variant="body1" sx={{fontWeight: 600}}>{formattedEventDate}</Typography>
                                </Stack>
                            </Stack>

                            <Stack direction="row" spacing={1.25}
                                   sx={{p: 2.5, borderLeft: {md: `1px solid ${colors.border}`}}}>
                                <Stack spacing={0.5}>
                                    <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
                                        <AccessTimeOutlinedIcon sx={{fontSize: 18, color: colors.mutedForeground}}/>
                                        <Typography variant="caption"
                                                    sx={{
                                                        textTransform: "uppercase",
                                                        fontSize: 14,
                                                        color: colors.mutedForeground
                                                    }}>
                                            Zeitplan
                                        </Typography>
                                    </Box>
                                    <Typography variant="body1" sx={{fontWeight: 600}}>
                                        {formattedStartTime} - {formattedEndTime}
                                    </Typography>
                                    {eventDetail.assemblyTime && (
                                        <Typography variant="caption"
                                                    sx={{fontSize: 14, color: colors.mutedForeground}}>
                                            Besammlung {formattedAssemblyTime}
                                        </Typography>
                                    )}
                                </Stack>
                            </Stack>
                        </Box>

                        <Stack direction="row" spacing={1.25} sx={{p: 2.5}}>
                            <Stack spacing={0.5}>
                                <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
                                    <LocationOnOutlinedIcon sx={{fontSize: 18, color: colors.mutedForeground}}/>
                                    <Typography variant="caption"
                                                sx={{
                                                    textTransform: "uppercase",
                                                    fontSize: 14,
                                                    color: colors.mutedForeground
                                                }}>
                                        Veranstaltungsort
                                    </Typography>
                                </Box>
                                <Typography variant="body1"
                                            sx={{fontWeight: 600}}>{eventDetail.location?.name}</Typography>
                                <Typography variant="body2"
                                            sx={{color: colors.mutedForeground}}>
                                    {eventDetail.location?.street}
                                    {eventDetail.location?.postcode && `, ${eventDetail.location.postcode}`}
                                    {eventDetail.location?.city && ` ${eventDetail.location.city}`}
                                </Typography>
                            </Stack>
                        </Stack>

                        <Box sx={{px: 2.5, pb: 2.5}}>
                            <GoogleMapsLocationPreview location={eventDetail.location}/>
                        </Box>
                    </Box>

                    <Box
                        sx={{
                            display: "grid",
                            gridTemplateColumns: {xs: "1fr", md: "1fr 1fr"},
                            gap: 2,
                        }}
                    >
                        <Box sx={{p: 2.5, border: `1px solid ${colors.border}`, borderRadius: 2, bgcolor: BG_COLOR}}>
                            <Stack direction="row" spacing={1} alignItems="center" sx={{mb: 1}}>
                                <ShoppingBagOutlinedIcon sx={{fontSize: 17, color: colors.primary}}/>
                                <Typography variant="caption"
                                            sx={{textTransform: "uppercase", fontWeight: 700}}>Material</Typography>
                            </Stack>
                            <Typography variant="body2"
                                        sx={{color: colors.mutedForeground}}>{eventDetail.material}</Typography>
                        </Box>

                        <Box sx={{p: 2.5, border: `1px solid ${colors.border}`, borderRadius: 2, bgcolor: BG_COLOR}}>
                            <Stack direction="row" spacing={1} alignItems="center" sx={{mb: 1}}>
                                <LightbulbOutlinedIcon sx={{fontSize: 17, color: colors.primary}}/>
                                <Typography variant="caption"
                                            sx={{textTransform: "uppercase", fontWeight: 700}}>Diverses</Typography>
                            </Stack>
                            <Typography variant="body2"
                                        sx={{color: colors.mutedForeground}}>{eventDetail.misc}</Typography>
                        </Box>
                    </Box>
                </Stack>

                <Stack spacing={2}>
                    <Box sx={{p: 2.5, border: `1px solid ${colors.border}`, borderRadius: 2, bgcolor: BG_COLOR}}>
                        <Typography variant="subtitle1" sx={{fontWeight: 700, mb: 2}}>Teilnahme bestätigen</Typography>
                        <ToggleButtonGroup
                            orientation="vertical"
                            value={response ?? null}
                            exclusive
                            onChange={(_, newValue: EventResponse | null) => {
                                if (isParticipationDisabled) {
                                    return;
                                }
                                if (newValue) {
                                    onResponseChange(newValue);
                                }
                            }}
                            aria-label="Teilnahme bestätigen"
                            fullWidth
                            sx={{gap: 1}}
                            disabled={isParticipationDisabled}
                        >
                            <ToggleButton
                                value="accepted"
                                color="success"
                                sx={{...ACCEPTED_TOGGLE_SX, py: 1.25, fontSize: "1rem", fontWeight: 700}}
                            >
                                ZUSAGE
                            </ToggleButton>
                            <ToggleButton
                                value="declined"
                                color="error"
                                sx={{...DECLINED_TOGGLE_SX, py: 1.25, fontSize: "1rem", fontWeight: 700}}
                            >
                                ABSAGE
                            </ToggleButton>
                        </ToggleButtonGroup>

                        <Box sx={{
                            mt: 2,
                            p: 1.5,
                            borderRadius: 1.5,
                            bgcolor: alpha(colors.destructive, 0.2),
                            textAlign: "center"
                        }}>
                            <Typography
                                variant="caption"
                                sx={{
                                    display: "block",
                                    textTransform: "uppercase",
                                    color: isRegistrationClosed ? "error.main" : "warning.main",
                                    fontWeight: 700,
                                }}
                            >
                                Anmeldefrist
                            </Typography>
                            <Typography variant="body1" sx={{fontWeight: 700}}>
                                {formattedRegistrationDeadline}
                            </Typography>
                        </Box>

                        <Box sx={{mt: 2}}>
                            <Typography variant="caption" sx={{
                                textTransform: "uppercase",
                                color: colors.mutedForeground,
                                fontWeight: 700
                            }}>
                                Verantwortlicher Kontakt
                            </Typography>
                            {eventDetail.responsibleContact && (
                                <Stack direction="row" spacing={1.25} alignItems="center" sx={{mt: 1}}>
                                    <Box
                                        sx={{
                                            width: 28,
                                            height: 28,
                                            borderRadius: "50%",
                                            display: "grid",
                                            placeItems: "center",
                                            bgcolor: alpha(colors.primary, 0.14),
                                            color: colors.primary,
                                        }}
                                    >
                                        <MailOutlineIcon sx={{fontSize: 16}}/>
                                    </Box>
                                    <Box>
                                        <Typography variant="body2"
                                                    sx={{color: colors.primary}}>{eventDetail.responsibleContact.firstName} {eventDetail.responsibleContact.lastName}</Typography>
                                        <Typography variant="body2"
                                                    sx={{color: colors.primary}}>{eventDetail.responsibleContact.email}</Typography>
                                    </Box>
                                </Stack>
                            )}
                        </Box>
                    </Box>

                    {canManageEvent && (
                        <Box sx={{p: 2.5, border: `1px solid ${colors.border}`, borderRadius: 2, bgcolor: BG_COLOR}}>
                            <Typography variant="subtitle1" sx={{fontWeight: 700, mb: 1.5}}>Statistiken</Typography>
                            {eventDetail.statistics ? (
                                <Stack spacing={1.25}>
                                    <Stack direction="row" justifyContent={SPACE_BETWEEN} alignItems="center">
                                        <Stack direction="row" spacing={1} alignItems="center"
                                               sx={{color: SUCCESS_COLOR}}>
                                            <CheckCircleOutlineIcon sx={{fontSize: 16}}/>
                                            <Typography variant="body2">Zusagen</Typography>
                                        </Stack>
                                        <Typography variant="body1"
                                                    sx={{fontWeight: 700}}>{eventDetail.statistics.accepted}</Typography>
                                    </Stack>
                                    <Stack direction="row" justifyContent={SPACE_BETWEEN} alignItems="center">
                                        <Stack direction="row" spacing={1} alignItems="center"
                                               sx={{color: colors.destructive}}>
                                            <HighlightOffIcon sx={{fontSize: 16}}/>
                                            <Typography variant="body2">Absagen</Typography>
                                        </Stack>
                                        <Typography variant="body1"
                                                    sx={{fontWeight: 700}}>{eventDetail.statistics.declined}</Typography>
                                    </Stack>
                                    <Stack direction="row" justifyContent={SPACE_BETWEEN} alignItems="center">
                                        <Stack direction="row" spacing={1} alignItems="center"
                                               sx={{color: colors.mutedForeground}}>
                                            <RadioButtonUncheckedIcon sx={{fontSize: 16}}/>
                                            <Typography variant="body2">Offen</Typography>
                                        </Stack>
                                        <Typography variant="body1"
                                                    sx={{fontWeight: 700}}>{eventDetail.statistics.open}</Typography>
                                    </Stack>

                                    <Box sx={{mt: 2, pt: 1.5, borderTop: `1px solid ${colors.border}`}}>
                                        <Typography variant="caption" sx={{
                                            textTransform: "uppercase",
                                            color: colors.mutedForeground,
                                            fontWeight: 700
                                        }}>
                                            Gesamt eingeladen
                                        </Typography>
                                        <Typography variant="h5" sx={{fontWeight: 800, color: colors.primary}}>
                                            {eventDetail.statistics.totalInvited}
                                        </Typography>
                                    </Box>
                                </Stack>
                            ) : (
                                <Typography variant="body2" sx={{color: colors.mutedForeground}}>
                                    Statistiken nicht verfügbar
                                </Typography>
                            )}
                        </Box>
                    )}
                </Stack>
            </Box>

            {canManageEvent && (
                <Box
                    sx={{border: `1px solid ${colors.border}`, borderRadius: 2, overflow: "hidden", bgcolor: BG_COLOR}}>
                    <Box sx={{
                        px: 2.5,
                        py: 1.5,
                        borderBottom: `1px solid ${colors.border}`,
                        display: "flex",
                        justifyContent: SPACE_BETWEEN,
                        gap: 1,
                        flexWrap: "wrap"
                    }}>
                        <Stack direction="row" spacing={1} alignItems="center">
                            <GroupOutlinedIcon sx={{fontSize: 18, color: colors.primary}}/>
                            <Typography variant="subtitle2" sx={{fontWeight: 700}}>Teilnehmerliste</Typography>
                        </Stack>
                        {eventDetail.statistics?.totalInvited && (
                            <Chip label={`${eventDetail.statistics.totalInvited} Personen total`} size="small"/>
                        )}
                    </Box>

                    <TableWithPagination
                        columns={participantColumns}
                        data={sortedParticipants.slice(
                            participantPage * participantPageSize,
                            participantPage * participantPageSize + participantPageSize,
                        )}
                        getRowId={(row, index) => row.memberId ?? String(index)}
                        getRowSx={(row) => row.email?.trim().toLowerCase() === eventOrganizerEmail ? {bgcolor: colors.organizerHighlight} : {}}
                        emptyMessage="Keine Teilnehmer gefunden"
                        containerSx={{border: "none", borderRadius: 0}}
                        footerLeft={
                            <Box sx={{display: "flex", alignItems: "center", gap: 0.5, bgcolor: colors.organizerHighlight, px: 1, py: 0.5, borderRadius: 1}}>
                                <StarIcon sx={{fontSize: 16, color: colors.organizerIcon}}/>
                                <Typography variant="caption" color="text.secondary">Verantwortlicher Kontakt</Typography>
                            </Box>
                        }
                        count={sortedParticipants.length}
                        page={participantPage}
                        rowsPerPage={participantPageSize}
                        onPageChange={setParticipantPage}
                        onRowsPerPageChange={(size) => {
                            setParticipantPageSize(size);
                            setParticipantPage(0);
                        }}
                    />
                </Box>
            )}

            {/* Event Dialog - Edit */}
            {canManageEvent && (
                <EventDialog
                    dialogTitle="Event bearbeiten"
                    mode="edit"
                    isOpen={isEditDialogOpen}
                    onClose={() => setIsEditDialogOpen(false)}
                    initialData={eventDetail}
                    eventId={eventDetail.id}
                    onRefetch={onRefetch}
                    onRefetchList={onRefetchList}
                    onSuccess={(message) => {
                        setIsEditDialogOpen(false);
                        setSuccessMessage(message);
                    }}
                />
            )}

            <ZSnackbar
                open={!!successMessage}
                message={successMessage}
                onClose={() => setSuccessMessage(null)}
            />
        </Box>
    );
}
