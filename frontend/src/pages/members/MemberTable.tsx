import { exportMembersCsv, useSearchMembers } from "@/api/generated/mitgliederverwaltung.ts";
import type { Group, GroupShort } from "@/api/model";
import type { Member } from "@/api/model/member.ts";
import { ConfirmDialog, HighlightedText } from "@/components/ConfirmDialog";
import { GroupChipList } from "@/components/GroupChip";
import { SearchInput } from "@/components/SearchInput";
import { useFilterStateRestoration } from "@/hooks/useFilterStateRestoration";
import { useMembersContext } from "@/pages/members/MemberContext";
import { colors } from "@/theme";
import { formatDate } from "@/utils/date_time.ts";
import { getErrorMessage } from "@/utils/errorHandler";
import { FilterService } from "@/utils/filter";
import { PAGE_NAMES } from "@/utils/filterStorage.ts";
import DeleteOutlineIcon from "@mui/icons-material/DeleteOutline";
import DownloadIcon from "@mui/icons-material/Download";
import Female from "@mui/icons-material/Female";
import Male from "@mui/icons-material/Male";
import Transgender from "@mui/icons-material/Transgender";
import {
    Box,
    Button,
    Divider,
    IconButton,
    MenuItem,
    Radio,
    Select,
    TableSortLabel,
    Tooltip,
    Typography,
} from "@mui/material";
import { AdapterDayjs } from "@mui/x-date-pickers/AdapterDayjs";
import { DatePicker } from "@mui/x-date-pickers/DatePicker";
import { LocalizationProvider } from "@mui/x-date-pickers/LocalizationProvider";
import { type ColumnDef } from "@tanstack/react-table";
import type { Dayjs } from "dayjs";
import dayjs from "dayjs";
import React, { useEffect, useMemo, useState, type ReactNode } from "react";
import { TableWithPagination } from "../../components/TableWithPagination";

/**
 * Triggers a browser download for a CSV blob returned by the backend.
 */
function downloadCsvBlob(filename: string, blob: Blob) {
    const url = URL.createObjectURL(blob);
    const link = document.createElement("a");

    link.href = url;
    link.download = filename;
    link.style.display = "none";
    document.body.appendChild(link);
    link.click();

    link.remove();
    URL.revokeObjectURL(url);
}

/**
 * Resolves derived boolean flags and the effective mode from raw props.
 * Extracted to reduce cognitive complexity of MembersTable.
 */
function resolveTableConfig(
    mode: MembersTableMode | undefined,
    onMemberAction: ((event: MemberActionEvent) => void | Promise<void>) | null | undefined,
    showActionsColumn: boolean,
) {
    const effectiveMode: MembersTableMode = mode ?? "edit";
    const isReadOnly = effectiveMode === "none";
    const canHandleRowAction = !isReadOnly && Boolean(onMemberAction);
    const canHandleDelete = !isReadOnly && effectiveMode === EDIT_DELETE && Boolean(onMemberAction);
    const shouldShowActionsColumn =
        !isReadOnly && showActionsColumn && (effectiveMode === "select" || effectiveMode === EDIT_DELETE);
    return {effectiveMode, canHandleRowAction, canHandleDelete, shouldShowActionsColumn};
}

/**
 * Returns the effective total element count depending on whether a filter is active.
 * Extracted to reduce cognitive complexity of MembersTable.
 */
function getEffectiveTotalElements(
    isFiltering: boolean,
    filteredElements: number,
    totalElements: number,
): number {
    return isFiltering ? filteredElements : totalElements;
}

function getGenderLabel(gender?: string) {
    switch (gender) {
        case "male":
            return "Männlich";
        case "female":
            return "Weiblich";
        case "other":
            return "Divers";
        default:
            return "";
    }
}


const EDIT_DELETE = "edit-delete";


// Different modes for viewing the table
type MemberActionType = "none" | "select" | "edit" | "delete";
type MembersTableMode = "none" | "select" | "edit" | typeof EDIT_DELETE;

// Safety to not accidentally delete a member when clicking a row
type RowActionType = Exclude<MemberActionType, "delete" | "none">;

export interface MemberActionEvent {
    type: MemberActionType;
    member: Member;
}

/**
 * Props passed into the column factory so columns can reference table-level callbacks.
 */
interface ColumnFactoryProps {
    readonly showActionsColumn: boolean;
    readonly renderActionsCell: (member: Member) => ReactNode;
}

/**
 * Props for the ActionCell component.
 */
interface ActionCellProps {
    readonly member: Member;
    readonly mode: MembersTableMode;
    readonly selectedMemberId: string | null;
    readonly isDeleting: boolean;
    readonly onAction: (member: Member) => void;
}

/**
 * ActionsCell component – renders action buttons for each member row, such as delete.
 * Receives member data and callbacks via props to handle delete actions.
 * Buttons are disabled based on the presence of callbacks and pending states.
 */
function ActionCell(props: Readonly<ActionCellProps>) {
    const {member, mode, selectedMemberId, isDeleting, onAction} = props;
    const canDelete = mode === EDIT_DELETE && Boolean(member.id);
    const canSelect = mode === "select" && Boolean(member.id);
    const isSelected = Boolean(selectedMemberId) && member.id === selectedMemberId;

    return (
        <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
            {canSelect && (
                <Radio
                    size="small"
                    checked={isSelected}
                    onClick={(event) => {
                        event.stopPropagation();
                    }}
                    onChange={() => {
                        onAction(member);
                    }}
                />
            )}
            {canDelete && (
                <IconButton
                    aria-label="Mitglied löschen"
                    size="small"
                    disabled={isDeleting}
                    onClick={(event) => {
                        event.stopPropagation();
                        onAction(member);
                    }}
                    sx={{color: colors.destructive}}
                >
                    <DeleteOutlineIcon fontSize="small"/>
                </IconButton>
            )}
        </Box>
    );
}

/**
 * Column definitions for the members table.
 * Kept outside MembersTable so only action rendering is mode-specific.
 */
function createColumns(
    {showActionsColumn, renderActionsCell}: ColumnFactoryProps,
): ColumnDef<Member>[] {
    const baseColumns: ColumnDef<Member>[] = [
        {
            accessorKey: "gender",
            header: "",
            cell: ({row}) => {
                const g = row.getValue<string | undefined>("gender");
                const map: Record<string, React.ReactNode> = {
                    male: <Male fontSize="small"/>,
                    female: <Female fontSize="small"/>,
                    other: <Transgender fontSize="small"/>
                };
                const label = getGenderLabel(g);

                if (!g || !map[g]) {
                    return <Typography variant="body2">-</Typography>;
                }

                return (
                    <Tooltip title={label} placement="top" arrow>
                        <Typography variant="body2" component="span"
                                    sx={{display: "inline-flex", alignItems: "center"}}>
                            {map[g]}
                        </Typography>
                    </Tooltip>
                );
            },
        },
        {
            accessorKey: "firstName",
            header: ({column}) => (
                <TableSortLabel
                    active={column.getIsSorted() !== false}
                    direction={column.getIsSorted() === "desc" ? "desc" : "asc"}
                    onClick={() => column.toggleSorting(column.getIsSorted() === "asc")}
                >
                    Vorname
                </TableSortLabel>
            ),
            cell: ({row}) => <Typography variant="body2">{row.getValue("firstName")}</Typography>,
        },
        {
            accessorKey: "lastName",
            header: ({column}) => (
                <TableSortLabel
                    active={column.getIsSorted() !== false}
                    direction={column.getIsSorted() === "desc" ? "desc" : "asc"}
                    onClick={() => column.toggleSorting(column.getIsSorted() === "asc")}
                >
                    Nachname
                </TableSortLabel>
            ),
            cell: ({row}) => <Typography variant="body2">{row.getValue("lastName")}</Typography>,
        },
        {
            accessorKey: "email",
            header: "Email",
            cell: ({row}) => (
                <Typography variant="body2" sx={{textTransform: "lowercase"}}>
                    {row.getValue("email")}
                </Typography>
            ),
        },
        {
            accessorKey: "phone",
            header: "Telefon",
            cell: ({row}) => {
                const phone = row.getValue<string>("phone");
                return <Typography variant="body2">{phone || "-"}</Typography>;
            },
        },
        {
            accessorKey: "birthDate",
            header: "Geburtsdatum",
            cell: ({row}) => (
                <Typography variant="body2">{formatDate(row.getValue("birthDate"))}</Typography>
            ),
        },
        {
            accessorKey: "groups",
            header: "Gruppe",
            cell: ({row}) => {
                const groups = row.getValue<Group[]>("groups");
                if (!groups?.length) {
                    return <Typography variant="body2">-</Typography>;
                }
                return (
                    <GroupChipList
                        groups={groups.map((g) => ({
                            key: g.shortName ?? "",
                            label: g.shortName ?? "",
                            color: g.color,
                        }))}
                    />
                );
            },
        },
    ];

    if (!showActionsColumn) {
        return baseColumns;
    }

    return [
        ...baseColumns,
        {
            id: "actions",
            enableHiding: false,
            cell: ({row}) => (
                <Box sx={{display: "flex", justifyContent: "flex-end"}}>
                    {renderActionsCell(row.original)}
                </Box>
            ),
        },
    ];
}

/**
 * Renders the loading state for MembersTable.
 */
function MembersLoadingState() {
    return (
        <Box sx={{display: "flex", justifyContent: "center", alignItems: "center", height: 256}}>
            <Typography>Lädt Mitglieder...</Typography>
        </Box>
    );
}

/**
 * Renders the error state for MembersTable.
 */
function MembersErrorState(props: Readonly<{ error: unknown; onRetry: () => void }>) {
    const {error, onRetry} = props;
    return (
        <Box sx={{
            display: "flex",
            flexDirection: "column",
            justifyContent: "center",
            alignItems: "center",
            height: 256,
            gap: 2,
        }}>
            <Box sx={{textAlign: "center"}}>
                <Typography variant="h6" sx={{color: "error.main", mb: 1}}>
                    Beim Laden der Mitglieder ist ein Fehler aufgetreten
                </Typography>
                <Typography variant="body2" sx={{color: colors.mutedForeground}}>
                    {getErrorMessage(error)}
                </Typography>
            </Box>
            <Button onClick={onRetry} variant="outlined">
                Erneut versuchen
            </Button>
        </Box>
    );
}




interface MembersTableProps {
    readonly mode?: MembersTableMode;
    readonly groups?: GroupShort[];
    readonly onMemberAction?: ((event: MemberActionEvent) => void | Promise<void>) | null;
    readonly selectedMemberId?: string | null;
    readonly showActionsColumn?: boolean;
    readonly onSearchStateChanged?: (hasSearch: boolean) => void;
}

const DATE_PATTERN = 'YYYY-MM-DD';

/**
 * MembersTable component – displays a sortable, filterable, and paginated table of members.
 */
export function MembersTable(props: Readonly<MembersTableProps>) {
    const {
        mode,
        onMemberAction,
        groups = [],
        selectedMemberId = null,
        showActionsColumn = true,
        onSearchStateChanged,
    } = props;

    /**
     * State for sorting, currently edited member for delete confirmation, delete error messages,
     * search string, and selected group filter.
     */
    const [memberToDelete, setMemberToDelete] = useState<Member | null>(null);
    const [deleteError, setDeleteError] = useState<string | null>(null);
    const [isExporting, setIsExporting] = useState(false);
    const [exportError, setExportError] = useState<string | null>(null);
    const [selectedBirthdateFrom, setSelectedBirthdateFrom] = useState<Dayjs | null>(null);
    const [selectedBirthdateTo, setSelectedBirthdateTo] = useState<Dayjs | null>(null);
    const [selectedGroups, setSelectedGroups] = useState<string[]>([]);

    const [searchString, setSearchString] = useState("");
    const [searchError, setSearchError] = useState<string | null>(null);

    /**
     * useSearchMembers hook to perform global search and group filtering on members.
     * Uses onError callback to capture and display search errors.
     */
    const {mutate: searchMembers, data: searchResponse, isPending: isSearchPending} = useSearchMembers({
        mutation: {
            onSuccess: () => {
                setSearchError(null);
            },
            onError: (err) => {
                setSearchError(getErrorMessage(err));
            }
        }
    });

    const hasSearch = Boolean(searchString);


    const birthDateFrom = selectedBirthdateFrom ? selectedBirthdateFrom.format(DATE_PATTERN) : undefined;
    const birthDateTo = selectedBirthdateTo ? selectedBirthdateTo.format(DATE_PATTERN) : undefined;
    const isFiltering = FilterService.hasActiveFilters(searchString, selectedGroups, birthDateFrom, birthDateTo);

    // Notify parent when search/filter state changes
    useEffect(() => {
        onSearchStateChanged?.(isFiltering);
    }, [isFiltering, onSearchStateChanged]);

    // Use restoration hook for filter state persistence
    const filterState = useMemo(() => ({
        searchString,
        selectedGroups,
        selectedBirthdateFrom: selectedBirthdateFrom?.format(DATE_PATTERN) || null,
        selectedBirthdateTo: selectedBirthdateTo?.format(DATE_PATTERN) || null,
    }), [searchString, selectedGroups, selectedBirthdateFrom, selectedBirthdateTo]);

    useFilterStateRestoration(PAGE_NAMES.members, filterState, (updates) => {
        if (updates.searchString !== undefined) {
            setSearchString(updates.searchString);
        }
        if (updates.selectedGroups !== undefined) {
            setSelectedGroups(updates.selectedGroups);
        }
        if (updates.selectedBirthdateFrom !== undefined && updates.selectedBirthdateFrom) {
            setSelectedBirthdateFrom(dayjs(updates.selectedBirthdateFrom));
        }
        if (updates.selectedBirthdateTo !== undefined && updates.selectedBirthdateTo) {
            setSelectedBirthdateTo(dayjs(updates.selectedBirthdateTo));
        }
    });
    const hasGroupFilter = selectedGroups.length > 0;

    const {
        members,
        isLoading,
        isFetching,
        isError,
        error,
        refresh,
        isDeleting,
        page,
        setPage,
        pageSize,
        setPageSize,
        totalElements,
    } = useMembersContext();

    // Derive effective mode and related flags from props to simplify conditional logic in the component.
    const {effectiveMode, canHandleRowAction, canHandleDelete, shouldShowActionsColumn} =
        resolveTableConfig(mode, onMemberAction, showActionsColumn);

    // Derive filtered members and totals from the search response when a filter is active.
    const {filteredMembers, filteredTotalElements} = useMemo(() => {
        if (!isFiltering) {
            return {filteredMembers: null, filteredTotalElements: 0};
        }
        return FilterService.extractFilteredResponse(searchResponse);
    }, [isFiltering, searchResponse]);

    // Determine which totals to use for pagination based on whether a filter is active.
    const effectiveTotalElements = getEffectiveTotalElements(
        isFiltering,
        filteredTotalElements,
        totalElements,
    );


    // Search parameters for debounced search
    const searchParams = useMemo(() => ({
        birthDateFrom,
        birthDateTo,
        size: pageSize,
        groups: hasGroupFilter ? selectedGroups : undefined,
    }), [hasGroupFilter, selectedGroups, birthDateFrom, birthDateTo, pageSize]);

    /**
     * Re-run the search when the base members are refreshed and an active search exists.
     * This ensures filtered results stay up-to-date when parent calls refresh().
     */
    useEffect(() => {
        if (isFiltering) {
            const searchRequest = FilterService.buildSearchRequest(
                searchString,
                selectedGroups,
                birthDateFrom,
                birthDateTo,
            );
            if (searchRequest) {
                searchMembers({data: searchRequest});
            }
        }
    }, [members, isFiltering, searchString, selectedGroups, birthDateFrom, birthDateTo, searchMembers]);

    /**
     * Keep the last filtered result while new requests are pending so the table does not flash unfiltered data.
     */
    const displayedMembers = useMemo(() => {
        return FilterService.getDisplayedMembers(
            members,
            filteredMembers,
            searchString,
            selectedGroups,
            birthDateFrom,
            birthDateTo,
        );
    }, [birthDateFrom, birthDateTo, filteredMembers, members, searchString, selectedGroups]);

    /**
     * Calls onMemberAction with the specified `type` if the function even exists.
     * `member` gets passed to know which row called the function
     */
    const dispatchAction = React.useCallback((type: RowActionType, member: Member) => {
        if (!onMemberAction) {
            return;
        }
        onMemberAction({type, member});
    }, [onMemberAction]);

    /**
     * Closes the delete dialog and clears transient delete state.
     */
    const closeDeleteDialog = () => {
        if (isDeleting) {
            return;
        }
        // Calling this effectively closes the dialog
        setMemberToDelete(null);
        setDeleteError(null);
    };

    /**
     * Confirms deletion and emits the parent delete action.
     * Keeps the dialog open when an error occurs so feedback can be shown.
     */
    const handleConfirmDelete = async () => {
        if (!memberToDelete || !canHandleDelete) {
            return;
        }
        setDeleteError(null);
        try {
            await Promise.resolve(onMemberAction?.({type: "delete", member: memberToDelete}));
            setMemberToDelete(null);
        } catch (e) {
            setDeleteError(getErrorMessage(e));
        }
    };

    /**
     * Opens the delete confirmation dialog for a specific member.
     */
    const handleRequestDelete = React.useCallback((member: Member) => {
        if (!canHandleDelete) {
            return;
        }
        setDeleteError(null);
        setMemberToDelete(member);
    }, [canHandleDelete]);

    // Handler for row clicks. Depending on the mode, it either selects the member or triggers edit action.
    const handleRowClick = (member: Member) => {
        if (!canHandleRowAction) {
            return;
        }
        if (effectiveMode === "none") {
            return;
        }
        if (effectiveMode === "select") {
            dispatchAction("select", member);
            return;
        }
        dispatchAction("edit", member);
    };

    // Handler for action cell clicks. Depending on the mode, it either selects the member or triggers delete action.
    const handleActionCellClick = React.useCallback((member: Member) => {
        if (effectiveMode === "none") {
            return;
        }
        if (effectiveMode === "select") {
            dispatchAction("select", member);
            return;
        }
        if (effectiveMode === EDIT_DELETE) {
            handleRequestDelete(member);
        }
    }, [dispatchAction, effectiveMode, handleRequestDelete]);

    /**
     * Memoized column definitions for the table, created using the createColumns factory function.
     */
    const columns = useMemo<ColumnDef<Member>[]>(
        () => createColumns({
            showActionsColumn: shouldShowActionsColumn,
            renderActionsCell: (member) => (
                <ActionCell
                    member={member}
                    mode={effectiveMode}
                    selectedMemberId={selectedMemberId}
                    isDeleting={isDeleting}
                    onAction={handleActionCellClick}
                />
            ),
        }),
        [effectiveMode, handleActionCellClick, isDeleting, selectedMemberId, shouldShowActionsColumn],
    );

    /**
     * Handler for exporting members as CSV.
     */
    const handleExportCsv = async () => {
        setExportError(null);
        setIsExporting(true);

        try {
            const searchRequest = FilterService.buildSearchRequest(
                searchString,
                selectedGroups,
                birthDateFrom,
                birthDateTo,
            );
            const response = await exportMembersCsv(searchRequest);

            // Don't change this code even if the IDE says it's bad, otherwise CSV doesn't get exported properly
            const csvBlob = response instanceof Blob
                ? response
                : new Blob([typeof response === "string" ? response : JSON.stringify(response)], {
                    type: "text/csv;charset=utf-8;",
                });

            const hasActiveFilter = Boolean(searchRequest);
            const filename = hasActiveFilter ? "mitglieder_gefiltert.csv" : "mitglieder.csv";
            downloadCsvBlob(filename, csvBlob);
        } catch (e) {
            setExportError(getErrorMessage(e));
        } finally {
            setIsExporting(false);
        }
    };

    const isEmptyDataset = members.length === 0;
    const isPageTransitioning = isFetching || (isFiltering && isSearchPending);

    if (isLoading && !isFiltering && members.length === 0) {
        return <MembersLoadingState/>;
    }
    if (isError) {
        return <MembersErrorState error={error} onRetry={refresh}/>;
    }

    return (
        <Box sx={{width: "100%"}}>
            <Box
                sx={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "space-between",
                    gap: 2,
                    flexWrap: "wrap",
                    py: 2,
                }}
            >
                <Box sx={{display: "flex", alignItems: "center", gap: 2, flexWrap: "wrap"}}>
                <SearchInput
                    variant="text"
                    searchTerm={searchString}
                    onSearch={(value) => {
                        setSearchString(value);
                        setPage(1);
                    }}
                    searchFn={searchMembers}
                    searchParams={searchParams}
                    sx={{width: 256}}
                    enabled={hasSearch || hasGroupFilter || Boolean(birthDateFrom) || Boolean(birthDateTo)}
                    placeholder="Suchen"
                    size="small"
                />
                    <Select
                        size="small"
                        multiple
                        value={selectedGroups}
                        onChange={(e) => {
                            const value = typeof e.target.value === 'string' ? e.target.value.split(',') : e.target.value;
                            if (value.includes("")) {
                                setSelectedGroups([]);
                                setPage(1);
                                return;
                            }
                            setSelectedGroups(value);
                            setPage(1);
                        }}
                        sx={{minWidth: 192}}
                        displayEmpty
                        renderValue={(selected) =>
                            !selected || (Array.isArray(selected) && selected.length === 0)
                                ? 'Alle Gruppen'
                                : (selected).join(', ')
                        }
                    >
                        <MenuItem value="">
                            <em>Alle Gruppen</em>
                        </MenuItem>
                        <Divider/>
                        {groups.map((group) => (
                            <MenuItem key={group.shortName} value={group.shortName}>
                                {group.shortName}
                            </MenuItem>
                        ))}
                    </Select>
                    <LocalizationProvider
                        dateAdapter={AdapterDayjs}
                        adapterLocale="de"
                        localeText={{
                            cancelButtonLabel: "Abbrechen",
                            okButtonLabel: "OK",
                        }}
                    >
                        <DatePicker
                            label="Geburtsdatum ab"
                            value={selectedBirthdateFrom}
                            onChange={(newValue) => {
                                setSelectedBirthdateFrom(newValue);
                                setPage(1);
                            }}
                            slotProps={{textField: {size: "small", sx: {width: 180}}}}
                        />
                        <DatePicker
                            label="Geburtsdatum bis"
                            value={selectedBirthdateTo}
                            onChange={(newValue) => {
                                setSelectedBirthdateTo(newValue);
                                setPage(1);
                            }}
                            slotProps={{textField: {size: "small", sx: {width: 180}}}}
                        />
                    </LocalizationProvider>
                </Box>
                <Button
                    variant="outlined"
                    startIcon={<DownloadIcon/>}
                    onClick={handleExportCsv}
                    disabled={isExporting}
                >
                    {isExporting ? "CSV wird exportiert..." : "CSV exportieren"}
                </Button>
            </Box>

            <TableWithPagination
                columns={columns}
                data={displayedMembers}
                getRowId={(row, index) => row.id ?? `member-row-${index}`}
                onRowClick={canHandleRowAction ? handleRowClick : undefined}
                isFetching={isPageTransitioning}
                emptyMessage={isEmptyDataset ? "Keine Daten verfügbar." : "Keine Mitglieder gefunden"}
                count={effectiveTotalElements}
                page={page - 1}
                rowsPerPage={pageSize}
                onPageChange={(newPage) => setPage(newPage + 1)}
                onRowsPerPageChange={(newPageSize) => {
                    setPageSize(newPageSize);
                    setPage(1);
                }}
            />

            {exportError && (
                <Typography variant="body2" color="error" sx={{pb: 1}} role="alert">
                    {exportError}
                </Typography>
            )}

            {searchError && (
                <Typography variant="body2" color="error" sx={{pb: 1}} role="alert">
                    {searchError}
                </Typography>
            )}

            <ConfirmDialog
                open={Boolean(memberToDelete)}
                title="Mitglied löschen?"
                text={<>Möchten Sie <HighlightedText>{memberToDelete?.firstName} {memberToDelete?.lastName}</HighlightedText> wirklich löschen? Diese Aktion kann nicht rückgängig gemacht werden.</>}
                confirmLabel="Löschen bestätigen"
                confirmColor="error"
                errorMessage={deleteError}
                isPending={isDeleting}
                onClose={closeDeleteDialog}
                onConfirm={handleConfirmDelete}
            />
        </Box>
    );
}
