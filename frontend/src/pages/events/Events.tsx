import {
    useDeleteEvent,
    useGetEvent,
    useListEvents,
    useListGroups,
    useSearchEvents,
    useSetEventParticipation,
} from "@/api/generated/mitgliederverwaltung";
import type {Event, EventDetail, GroupShort, ParticipationStatus} from "@/api/model";
import {EventType} from "@/api/model";
import type {EventPage} from "@/api/model/eventPage";
import {ConfirmDialog, HighlightedText} from "@/components/ConfirmDialog";
import {SearchInput} from "@/components/SearchInput";
import {TableWithPagination} from "@/components/TableWithPagination";
import {useUserContext} from "@/context/UserContext";
import {usePageFilterState} from "@/hooks/usePageFilterState";
import {getErrorMessage} from "@/utils/errorHandler";
import {getEventTypeTranslation} from "@/utils/eventTypeTranslations";
import AddIcon from "@mui/icons-material/Add";
import {PageHeader} from "@/components/PageHeader";
import {Alert, Box, Button, Divider, MenuItem, Select, Stack} from "@mui/material";
import type {ColumnDef} from "@tanstack/react-table";
import {useMemo, useState, useEffect} from "react";
import {useNavigate, useParams} from "react-router-dom";
import EventDetailsView from "./EventDetailsView";
import type {EventResponse} from "./types";
import {EventDialog} from "./dialog/EventDialog";
import {getParticipationState} from "./participationUtils";
import {SPACE_BETWEEN,} from "./eventStyles";
import {
    EventActionsCell,
    EventDateCell,
    EventLocationCell,
    EventNameCell,
    EventResponseCell,
    EventStatisticsCell
} from "./EventTableCells";
import {PAGE_NAMES} from "@/utils/filterStorage.ts";
import { updateEventParticipation } from "./eventParticipation";
import ZSnackbar from "@/components/ZSnackbar.tsx";
import {ROUTES} from "@/data/routes.ts";

const SUCCESS_RESPONSE = 200;

type EventDetailResponseShape = {
    status: number;
    data: EventDetail;
};

// check shape of event detail response to support both the full response object and the body directly
function isEventDetailResponseShape(value: unknown): value is EventDetailResponseShape {
    return typeof value === "object" && value !== null && "status" in value && "data" in value;
}

// Normalize various possible representations of participation status to a consistent EventResponse type used in the UI.
function getResponseFromStatus(status?: ParticipationStatus | null): EventResponse | undefined {
    if (!status) {
        return undefined;
    }
    return status === "accepted" || status === "declined" ? status : undefined;
}

// Props for createEventColumns function
type EventColumnsProps = {
    isAdmin: boolean;
    getEventResponse: (id?: string | null, fallbackStatus?: ParticipationStatus | null) => EventResponse | undefined;
    handleParticipationChange: (eventId: string, newValue: EventResponse) => Promise<void>;
    handleDeleteClick: (event: Event) => void;
};

/**
 * Creates the column definitions for the events table,
 * including conditional columns for admin users and the participation response column.
 */
function createEventColumns({
    isAdmin,
    getEventResponse,
    handleParticipationChange,
    handleDeleteClick,
}: EventColumnsProps): ColumnDef<Event>[] {
    const cols: ColumnDef<Event>[] = [
        {
            accessorKey: "name",
            header: "Event und Gruppe",
            cell: ({row}) => (
                <EventNameCell event={row.original}/>
            ),
        },
        {
            accessorKey: "date",
            header: "Datum und Zeit",
            cell: ({row}) => (
                <EventDateCell event={row.original}/>
            ),
        },
        {
            accessorKey: "location",
            header: "Ort",
            cell: ({row}) => (
                <EventLocationCell event={row.original}/>
            ),
        },
    ];

    if (isAdmin) {
        cols.push({
            accessorKey: "statistics",
            header: "Teilnehmer-Statistik",
            cell: ({row}) => (
                <EventStatisticsCell event={row.original}/>
            ),
        });
    }

    cols.push({
        accessorKey: "myParticipation",
        header: "Meine Rückmeldung",
        cell: ({row}) => {
            const {isParticipationDisabled} = getParticipationState({
                registrationDeadline: row.original.registrationDeadline,
                participationStatus: row.original.myParticipation,
            });

            return (
                <EventResponseCell
                    event={row.original}
                    response={getEventResponse(row.original.id, row.original.myParticipation)}
                    onResponseChange={handleParticipationChange}
                    isDisabled={isParticipationDisabled}
                />
            );
        },
    });

    if (isAdmin) {
        cols.push({
            accessorKey: "id",
            header: "Aktionen",
            cell: ({row}) => (
                <EventActionsCell
                    event={row.original}
                    onDeleteClick={handleDeleteClick}
                />
            ),
            meta: {
                align: "right",
            },
        });
    }

    return cols;
}

// Component to display error messages related to events, including list loading, detail loading, group loading, searching, and participation updates.
function EventErrors(
    {
        listError,
        detailError,
        groupsError,
        searchError,
        participationError,
        onClearSearch,
        onClearParticipation,
    }: {
        listError: string | null;
        detailError: string | null;
        groupsError: string | null;
        searchError: string | null;
        participationError: string | null;
        onClearSearch: () => void;
        onClearParticipation: () => void;
    }) {
    return (
        <>
            {listError && <Alert severity="error">{listError}</Alert>}
            {detailError && <Alert severity="error">{detailError}</Alert>}
            {groupsError && <Alert severity="error">{groupsError}</Alert>}
            {searchError && <Alert severity="error" onClose={onClearSearch}>{searchError}</Alert>}
            {participationError && <Alert severity="error" onClose={onClearParticipation}>{participationError}</Alert>}
        </>
    );
}

export default function Events() {
    const {isAdmin, isTrainer, currentUser} = useUserContext();
    const [groupFilter, setGroupFilter] = useState("all");
    const [eventTypeFilters, setEventTypeFilters] = useState<EventType[]>([]);
    const [searchString, setSearchString] = useState("");
    const [searchError, setSearchError] = useState<string | null>(null);
    const [responses, setResponses] = useState<Record<string, EventResponse>>({});
    const [isEventDialogOpen, setIsEventDialogOpen] = useState(false);
    const [successMessage, setSuccessMessage] = useState<string | null>(null);
    const [page, setPage] = useState(1);
    const [pageSize, setPageSize] = useState(10);

    const [eventParticipationError, setEventParticipationError] = useState<string | null>(null);
    const [isInitialized, setIsInitialized] = useState(false);

    // Get restore and save functions for filter state
    const { restoreState, saveState } = usePageFilterState(PAGE_NAMES.events);

    // Restore filter state on mount
    useEffect(() => {
        const savedState = restoreState();
        if (savedState) {
            setGroupFilter(savedState.groupFilter ?? "all");
            setEventTypeFilters(savedState.eventTypeFilters ?? []);
            setSearchString(savedState.searchString ?? "");
            setPage(savedState.page ?? 1);
            setPageSize(savedState.pageSize ?? 10);
            setResponses(savedState.responses ?? {});
        }
        setIsInitialized(true);
    }, []);

    // Save filter state whenever filters change (after initialization)
    useEffect(() => {
        if (isInitialized) {
            saveState({
                groupFilter,
                eventTypeFilters,
                searchString,
                page,
                pageSize,
                responses,
            });
        }
    }, [isInitialized, groupFilter, eventTypeFilters, searchString, page, pageSize, responses, saveState]);

    const {
        data,
        isLoading,
        error: listErrorObj,
        isError: isListError,
        refetch: refetchEvents
    } = useListEvents({page, size: pageSize});
    const listEventsError = isListError ? getErrorMessage(listErrorObj) : null;

    const {mutate: searchEventsMutate, data: searchData, isPending: isSearchLoading} = useSearchEvents({
        mutation: {
            onSuccess: () => setSearchError(null),
            onError: (error) => setSearchError(getErrorMessage(error)),
        },
    });

    const hasGroupFilter = groupFilter !== "all";
    const hasEventTypeFilter = eventTypeFilters.length > 0;
    const hasSearch = Boolean(searchString);
    const isSearchActive = hasSearch || hasGroupFilter || hasEventTypeFilter;

    const eventPage = isSearchActive
        ? (searchData as EventPage | null | undefined)
        : (data as EventPage | null | undefined);

    const events = eventPage?.content ?? [];
    const totalElements = eventPage?.totalElements ?? 0;

    const {eventId: eventIdParam} = useParams<{eventId: string}>();
    const navigate = useNavigate();
    const showDetail = Boolean(eventIdParam);
    const [selectedEvent, setSelectedEvent] = useState<Event | null>(null);

    const activeEventId = eventIdParam ?? selectedEvent?.id ?? '';
    const {
        data: eventDetailResponse,
        isLoading: isDetailLoading,
        error: detailErrorObj,
        isError: isDetailError,
        refetch: refetchEventDetail
    } = useGetEvent(
        activeEventId,
        {
            query: {
                enabled: !!activeEventId,
            }
        }
    );
    const detailError = isDetailError ? getErrorMessage(detailErrorObj) : null;

    /**
     * `customAxios` in this project returns `res.data`, so generated hooks may return
     * either the full response object ({status, data}) or the body directly.
     * Support both shapes here.
     */
    let eventDetail: EventDetail | undefined;

    if (!eventDetailResponse) {
        eventDetail = undefined;
    } else if (isEventDetailResponseShape(eventDetailResponse)) {
        eventDetail = eventDetailResponse.status === SUCCESS_RESPONSE ? eventDetailResponse.data : undefined;
    } else {
        // assume the hook returned the body directly
        eventDetail = eventDetailResponse as unknown as EventDetail;
    }

    const [eventToDelete, setEventToDelete] = useState<{ id: string; name: string } | null>(null);
    const [deleteError, setDeleteError] = useState<string | null>(null);
    const {mutateAsync: deleteEventAsync} = useDeleteEvent();
    const {mutateAsync: setEventParticipationAsync} = useSetEventParticipation();
    const {data: groupsData, error: groupsErrorObj, isError: isGroupsError} = useListGroups({
        query: {
            enabled: isAdmin,
        },
    });
    const groupsError = isGroupsError ? getErrorMessage(groupsErrorObj) : null;
    const groups = useMemo(() => {
        const rawGroups = groupsData as unknown;
        if (Array.isArray(rawGroups)) {
            return rawGroups as GroupShort[];
        }
        return [];
    }, [groupsData]);

    // Search events with debounce
    const searchParams = {
        page,
        groupId: hasGroupFilter ? groupFilter : undefined,
        types: hasEventTypeFilter ? eventTypeFilters : undefined,
        size: pageSize,
    };

    // Determine the member ID of the current user, which is needed for participation updates
    let currentMemberId: string | undefined;
    if (typeof currentUser?.userId === "string" || typeof currentUser?.userId === "number") {
        currentMemberId = String(currentUser.userId);
    }

    const closeDeleteDialog = () => {
        setEventToDelete(null);
        setDeleteError(null);
    };

    const handleConfirmDelete = async () => {
        if (!eventToDelete) {
            return;
        }
        setDeleteError(null);
        try {
            await deleteEventAsync({id: eventToDelete.id});
            await refetchEvents();
            setEventToDelete(null);
            setSuccessMessage("Event erfolgreich gelöscht: " + eventToDelete.name);
        } catch (error) {
            setDeleteError(getErrorMessage(error));
        }
    };

    const handleDeleteClick = (event: Event) => {
        setEventToDelete({id: event.id ?? "", name: event.name ?? ""});
    }

    const handleEventTypeFilterChange = (value: string[]) => {
        setPage(1);
        if (value.includes("all-types")) {
            setEventTypeFilters([]);
            return;
        }

        setEventTypeFilters(value as EventType[]);
    };

    const getEventResponse = (id?: string | null, fallbackStatus?: ParticipationStatus | null) => {
        if (!id) {
            return undefined;
        }
        if (responses[id]) {
            return responses[id];
        }
        return getResponseFromStatus(fallbackStatus);
    };

    /**
     * Handles changes to the user's participation response for an event.
     * It optimistically updates the UI to reflect the new response immediately, then calls the API to persist the change.
     * If the API call fails, it rolls back the UI to the previous state.
     *
     * @param eventId
     * @param newValue
     * @returns void
     */
    const handleParticipationChange = async (eventId: string, newValue: EventResponse) => {
        if (!eventId || !currentMemberId) {
            return;
        }

        const refetchFns: Array<() => Promise<unknown> | void> = [refetchEvents];
        // Only refetch detail if the detail view is actually open for this event
        if (showDetail && selectedEvent?.id === eventId) {
            refetchFns.push(refetchEventDetail);
        }

        const previousResponse = responses[eventId];
        setResponses((prev) => ({...prev, [eventId]: newValue}));

        try {
            await updateEventParticipation({
                eventId,
                setEventParticipationAsync,
                memberId: currentMemberId,
                status: newValue,
                refetches: refetchFns,
            });

            setSelectedEvent((prev) => (prev?.id === eventId
                ? {
                    ...prev,
                    myParticipation: newValue as ParticipationStatus,
                }
                : prev));
        } catch (error) {
            setEventParticipationError(getErrorMessage(error));
            setResponses((prev) => {
                const next = {...prev};
                if (previousResponse) {
                    next[eventId] = previousResponse;
                } else {
                    delete next[eventId];
                }
                return next;
            });
        }
    };

    const detailResponse = getEventResponse(
        selectedEvent?.id,
        eventDetail?.myParticipation ?? selectedEvent?.myParticipation,
    );

    // Defines the columns for the events table,
    // including conditional columns for admin users and the participation response column.
    const columns = useMemo(() => {
        return createEventColumns({
            isAdmin,
            getEventResponse,
            handleParticipationChange,
            handleDeleteClick,
        });
    }, [isAdmin, responses]);

    if (showDetail) {
        return (
            <EventDetailsView
                eventDetail={eventDetail}
                isLoading={isDetailLoading}
                error={detailError}
                response={detailResponse}
                onResponseChange={(value) => {
                    if (!selectedEvent?.id) {
                        return;
                    }
                    void handleParticipationChange(selectedEvent.id ?? "", value);
                }}
                onBack={() => {
                    navigate(ROUTES.EVENTS);
                    setSelectedEvent(null);
                }}

                onRefetch={refetchEventDetail}
                onRefetchList={refetchEvents}
            />
        );
    }

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
            <Box
                sx={{
                    display: "flex",
                    flexDirection: {xs: "column", sm: "row"},
                    alignItems: "flex-start",
                    justifyContent: SPACE_BETWEEN,
                    gap: 2,
                }}
            >
                <PageHeader
                    title="Events"
                    description={isAdmin
                        ? "Verwalte Vereinsveranstaltungen, verfolge Teilnahmen und plane Termine."
                        : "Hier findest du alle anstehenden Termine und kannst deine Teilnahme bestätigen"}
                />

                {(isAdmin || isTrainer) && (
                    <Button
                        variant="contained"
                        startIcon={<AddIcon/>}
                        onClick={() => setIsEventDialogOpen(true)}
                    >
                        Event hinzufügen
                    </Button>
                )}
            </Box>

            <EventErrors
                listError={listEventsError}
                detailError={detailError}
                groupsError={groupsError}
                searchError={searchError}
                participationError={eventParticipationError}
                onClearSearch={() => setSearchError(null)}
                onClearParticipation={() => setEventParticipationError(null)}
            />

            <Stack spacing={2.5}>
                <Box
                    sx={{
                        display: "flex",
                        alignItems: "center",
                        justifyContent: SPACE_BETWEEN,
                        gap: 2,
                        flexWrap: "wrap",
                        py: 2,
                    }}
                >
                    <Box
                        sx={{
                            display: "flex",
                            alignItems: "center",
                            gap: 2,
                            flexWrap: "wrap",
                        }}
                    >
                    <SearchInput
                        variant="text"
                        searchTerm={searchString}
                        onSearch={(value) => {
                            setSearchString(value)
                            setPage(1)
                        }}
                        searchFn={searchEventsMutate}
                        searchParams={searchParams}
                        sx={{width: 256}}
                        enabled={isSearchActive}
                        placeholder="Suchen"
                        size="small"
                    />
                        {isAdmin && (
                            <Select
                                size="small"
                                value={groupFilter}
                                onChange={(event) => {
                                    setGroupFilter(event.target.value)
                                    setPage(1)
                                }}
                                sx={{minWidth: 192}}
                            >
                                <MenuItem value="all">Alle Gruppen</MenuItem>
                                <Divider/>
                                {groups.map((group) => (
                                    <MenuItem key={group.shortName} value={group.id}>
                                        {group.shortName}
                                    </MenuItem>
                                ))}
                            </Select>
                        )}
                        <Select
                            size="small"
                            multiple
                            value={eventTypeFilters}
                            onChange={(event) => {
                                const value = typeof event.target.value === 'string' ? event.target.value.split(',') : event.target.value;
                                handleEventTypeFilterChange(value);
                            }}
                            sx={{minWidth: 192}}
                            displayEmpty
                            renderValue={(selected) =>
                                !selected || (Array.isArray(selected) && selected.length === 0)
                                    ? 'Alle Event-Typen'
                                    : selected.map((type) => getEventTypeTranslation(type)).join(', ')
                            }
                        >
                            <MenuItem value="all-types">
                                <em>Alle Event-Typen</em>
                            </MenuItem>
                            <Divider/>
                            {Object.values(EventType).map((type) => (
                                <MenuItem key={type} value={type}>
                                    {getEventTypeTranslation(type)}
                                </MenuItem>
                            ))}
                        </Select>
                    </Box>
                </Box>

                <TableWithPagination
                    columns={columns}
                    data={events}
                    getRowId={(row) => row.id ?? ""}
                    onRowClick={(row) => {
                        setSelectedEvent(row);
                        navigate(`${ROUTES.EVENTS}/${row.id}`);
                    }}
                    isFetching={isSearchActive ? isSearchLoading : isLoading}
                    emptyMessage="Keine Events vorhanden"
                    count={totalElements}
                    page={page - 1}
                    rowsPerPage={pageSize}
                    onPageChange={(newPage) => setPage(newPage + 1)}
                    onRowsPerPageChange={(newSize) => {
                        setPageSize(newSize);
                        setPage(1);
                    }}
                />


            </Stack>

            <ConfirmDialog
                open={Boolean(eventToDelete)}
                title="Event löschen?"
                text={<>Möchten Sie <HighlightedText>{eventToDelete?.name}</HighlightedText> wirklich löschen?
                    Diese Aktion kann nicht rückgängig gemacht werden.</>}
                confirmLabel="Löschen bestätigen"
                confirmColor="error"
                errorMessage={deleteError}
                onClose={closeDeleteDialog}
                onConfirm={handleConfirmDelete}
            />

            {/* Event Dialog - Create */}
            <EventDialog
                dialogTitle="Neues Event erstellen"
                mode="create"
                isOpen={isEventDialogOpen}
                onClose={() => setIsEventDialogOpen(false)}
                onRefetchList={refetchEvents}
                onSuccess={(message) => {
                    setSuccessMessage(message);
                    setIsEventDialogOpen(false);
                }}
            />

            {/* Success Snackbar */}
            <ZSnackbar
                open={!!successMessage}
                message={successMessage}
                onClose={() => setSuccessMessage(null)}
            />
        </Box>
    );
}
