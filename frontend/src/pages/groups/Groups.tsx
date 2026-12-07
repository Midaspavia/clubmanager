import {useMemo, useState, useEffect} from "react";
import {useNavigate, useParams} from "react-router-dom";
import SearchIcon from "@mui/icons-material/Search";
import WarningAmberIcon from "@mui/icons-material/WarningAmber";
import {
    Alert,
    Box,
    Button,
    Divider,
    InputAdornment,
    Paper,
    Typography,
} from "@mui/material";
import {alpha} from "@mui/material/styles";
import {
    useGetGroup,
    useListGroups,
    useRemoveMemberFromGroup,
    useDeleteGroup
} from "@/api/generated/mitgliederverwaltung";
import type {Group, GroupMember, GroupShort} from "@/api/model";
import {getErrorMessage} from "@/utils/errorHandler";
import {colors} from "@/theme";
import {GroupsTable} from "@/pages/groups/GroupsTable";
import AddIcon from "@mui/icons-material/Add";
import EditOutlinedIcon from "@mui/icons-material/EditOutlined";
import {ConfirmDialog, HighlightedText} from "@/components/ConfirmDialog";
import {PageHeader} from "@/components/PageHeader";
import {GroupDialog} from "@/pages/groups/GroupDialog";
import {GroupMemberDialogs} from "@/pages/groups/GroupMemberDialogs";
import {FilterService} from "@/utils/filter";
import {usePageFilterState} from "@/hooks/usePageFilterState";
import {unwrapData} from "@/utils/unwrapData";
import {PAGE_NAMES} from "@/utils/filterStorage.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";
import { SearchInput } from "@/components/SearchInput";
import {ROUTES} from "@/data/routes.ts";

const DEFAULT_PAGE_SIZE = 10;
const PAPER_BACKGROUND = "background.paper";
const FILTERED_GROUPS_STORAGE_KEY = "groups_filtered_list";

/**
 * Determines the ID of the currently selected group, falling back to the first available group
 * if the originally selected one is missing or invalid.
 *
 * @param groups - The full list of available groups.
 * @param selectedId - The currently tracked selected group ID.
 * @returns The resolved group ID, or null if the group list is empty.
 */
function getResolvedGroupId(groups: GroupShort[], selectedId: string | null): string | null {
    if (groups.length === 0) {
        return null;
    }
    if (selectedId && groups.some((group) => group.id === selectedId)) {
        return selectedId;
    }
    return groups[0].id ?? null;
}

/**
 * Calculates which group ID should be selected automatically after removing the current group.
 * Picks the next available group in the list, or the previous one if it was the last element.
 *
 * @param filteredGroups - The currently filtered list of groups.
 * @param currentId - The ID of the group that is being deleted.
 * @returns The ID of the next group to select, or null if no other groups remain.
 */
function determineNextSelectedGroupId(filteredGroups: GroupShort[], currentId: string): string | null {
    const currentIndex = filteredGroups.findIndex((g) => g.id === currentId);
    if (currentIndex === -1 || filteredGroups.length <= 1) {
        return null;
    }
    if (currentIndex < filteredGroups.length - 1) {
        return filteredGroups[currentIndex + 1].id ?? null;
    }
    return filteredGroups[currentIndex - 1].id ?? null;
}


/**
 * Component props for the GroupCard component.
 *
 * @property name - The name of the group to display on the card.
 * @property selected - A boolean indicating whether this group is currently selected.
 * @property onClick - A callback function that is called when the card is clicked.
 */
interface GroupCardProps {
    name: string;
    selected: boolean;
    color: string;
    onClick: () => void;
}

/**
 * Card component for displaying a group in the sidebar. Highlights if selected and calls onClick when clicked.
 *
 * @param name - The name of the group to display.
 * @param selected - Whether this group is currently selected.
 * @param onClick - Callback function to call when the card is clicked.
 * @param color - Color of Group
 * @returns A styled Box component representing the group card.
 */
function GroupCard({name, selected, color, onClick}: GroupCardProps) {
    const baseColor = color ?? colors.primary;

    return (
        <Box
            onClick={onClick}
            sx={{
                position: "relative",
                borderRadius: 1,
                py: 1.5,
                px: 1,
                pl: selected ? 1.5 : 1,
                bgcolor: selected ? alpha(baseColor, 0.3) : alpha(baseColor, 0.1),
                boxShadow: selected ? 5 : 1,
                cursor: "pointer",
                border: `1px solid ${selected ? baseColor : alpha(baseColor, 0.35)}`,
                transform: selected ? "translateX(2px)" : "none",
                transition: "background-color 160ms ease, box-shadow 160ms ease, border-color 160ms ease, transform 160ms ease",
                "&::before": selected
                    ? {
                        content: '""',
                        position: "absolute",
                        left: 0,
                        top: 8,
                        bottom: 8,
                        width: 4,
                        borderRadius: 999,
                        bgcolor: baseColor,
                    }
                    : undefined,
                "&:hover": {
                    bgcolor: selected ? alpha(baseColor, 0.34) : alpha(baseColor, 0.16),
                    boxShadow: selected ? 6 : 2,
                },
            }}
        >
            <Typography variant="body2" fontWeight={500}>
                {name}
            </Typography>
        </Box>
    );
}

/**
 * Main component for managing groups and their members. Displays a list of groups in a sidebar and the details
 * of the selected group, including its members, in the main area.
 * Allows searching and pagination of members, as well as removing members from the group.
 */
export default function Groups() {
    /**
     * State variables for managing the selected group, search inputs, pagination, and member removal process.
     */
    const {groupId: groupIdParam} = useParams<{groupId: string}>();
    const navigate = useNavigate();
    const selectedGroupId = groupIdParam ?? null;
    const setSelectedGroupId = (id: string | null) => navigate(id ? `${ROUTES.GROUPS}/${id}` : ROUTES.GROUPS, {replace: true});
    const [groupSearch, setGroupSearch] = useState("");
    const [memberSearch, setMemberSearch] = useState("");
    const [pageIndex, setPageIndex] = useState(0);
    const [pageSize, setPageSize] = useState(DEFAULT_PAGE_SIZE);
    const [memberToRemove, setMemberToRemove] = useState<GroupMember | null>(null);
    const [removeError, setRemoveError] = useState<string | null>(null);
    const [openAddMembers, setOpenAddMembers] = useState(false);
    const [openTransferMembers, setOpenTransferMembers] = useState(false);
    const [groupToDelete, setGroupToDelete] = useState<string | null>(null);
    const [deleteError, setDeleteError] = useState<string | null>(null);
    const [isFormDialogOpen, setIsFormDialogOpen] = useState(false)
    const [isEditDialogOpen, setIsEditDialogOpen] = useState(false)
    const [successMessage, setSuccessMessage] = useState<string | null>(null);
    const [isInitialized, setIsInitialized] = useState(false);

    // Get restore and save functions for filter state
    const { restoreState, saveState } = usePageFilterState(PAGE_NAMES.groups);

    // Restore filter state on mount
    useEffect(() => {
        const savedState = restoreState();
        if (savedState) {
            setSelectedGroupId(savedState.selectedGroupId ?? null);
            setGroupSearch(savedState.groupSearch ?? "");
            setMemberSearch(savedState.memberSearch ?? "");
            setPageIndex(savedState.pageIndex ?? 0);
            setPageSize(savedState.pageSize ?? DEFAULT_PAGE_SIZE);
        }
        setIsInitialized(true);
    }, []);

    // Save filter state whenever filters change (after initialization)
    useEffect(() => {
        if (isInitialized) {
            saveState({
                selectedGroupId,
                groupSearch,
                memberSearch,
                pageIndex,
                pageSize,
            });
        }
    }, [isInitialized, selectedGroupId, groupSearch, memberSearch, pageIndex, pageSize, saveState]);

    /**
     * useListGroups hook to fetch the list of groups.
     * The data is unwrapped using the unwrapData utility function, and memoized for performance.
     * The groups are sorted alphabetically by name for better user experience in the sidebar.
     */
    const {
        data: listGroupsData,
        isLoading: isLoadingGroups,
        error: listGroupsErrorObj,
        isError: isGroupListError,
        refetch: refetchGroups
    } = useListGroups();
    const listGroupsError = isGroupListError ? getErrorMessage(listGroupsErrorObj) : null;
    const groups = useMemo(() => {
        const data = unwrapData<GroupShort[]>(listGroupsData) ?? [];
        return [...data].sort((a, b) => (a.name ?? "").localeCompare(b.name ?? ""));
    }, [listGroupsData]);

    /**
     * useDeleteGroup hook to handle the deletion of a group.
     */
    const {mutateAsync: deleteGroupAsync, isPending: isPendingDelete} = useDeleteGroup();

    /**
     * Determining the currently selected group ID.
     * @returns
     * - the ID of the currently selected group
     * - null if no group is selected or if the selected group ID is not in the list of groups.
     */
    const resolvedSelectedGroupId = useMemo(
        () => getResolvedGroupId(groups, selectedGroupId),
        [groups, selectedGroupId]
    );

    /**
     * useGetGroup hook to fetch the details of the selected group, including its members.
     */
    const {
        data: selectedGroupData,
        isLoading: isLoadingSelectedGroup,
        error: groupErrorObj,
        isError: isGroupError,
        refetch: refetchSelectedGroup,
    } = useGetGroup(resolvedSelectedGroupId ?? "", {
        query: {enabled: Boolean(resolvedSelectedGroupId)},
    });
    const groupError = isGroupError ? getErrorMessage(groupErrorObj) : null;

    /**
     * useRemoveMemberFromGroup hook to handle the removal of a member from the selected group.
     */
    const {mutateAsync: removeMemberFromGroupAsync, isPending: isPendingRemove} = useRemoveMemberFromGroup();

    /**
     * Memoized list of groups filtered by the group search input.
     */
    const filteredGroups = useMemo(() => FilterService.filterGroups(groups, groupSearch), [groupSearch, groups]);

    /**
     * Save filtered groups to LocalStorage whenever filteredGroups changes.
     */
    useEffect(() => {
        const ids = filteredGroups.map(g => g.id).filter(Boolean) as string[];
        localStorage.setItem(FILTERED_GROUPS_STORAGE_KEY, JSON.stringify(ids));
    }, [filteredGroups]);

    /**
     * Memoized selected group details, unwrapped from the API response.
     */
    const selectedGroup = useMemo(() => unwrapData<Group>(selectedGroupData), [selectedGroupData]);
    const assignedMemberCount = selectedGroup?.members?.length ?? 0;

    /**
     * Memoized list of members filtered by the member search input.
     * When no search is active, group leaders are sorted to the top.
     */
    const filteredMembers = useMemo(() => {
        const filtered = FilterService.filterGroupMembers(selectedGroup?.members ?? [], memberSearch);
        if (!memberSearch) {
            return [...filtered].sort((a, b) => Number(b.isGroupLeader) - Number(a.isGroupLeader));
        }
        return filtered;
    }, [memberSearch, selectedGroup?.members]);

    /**
     * Calculating the total number of pages for pagination based on the number of filtered members
     * and the defined page size.
     */
    const totalPages = Math.max(1, Math.ceil(filteredMembers.length / pageSize));

    /**
     * Ensuring the current page index is within valid bounds (0 to totalPages - 1)
     */
    const safePageIndex = Math.max(0, Math.min(pageIndex, totalPages - 1));

    /**
     * Memoized list of members to display on the current page, based on the filtered members
     * and the current page index.
     */
    const visibleMembers = useMemo(() => {
        const startIndex = safePageIndex * pageSize;
        return filteredMembers.slice(startIndex, startIndex + pageSize);
    }, [filteredMembers, safePageIndex, pageSize]);

    /**
     * Boolean indicating whether a group is currently selected or not.
     */
    const hasSelectedGroup = resolvedSelectedGroupId !== null;

    /**
     * Closes the remove member dialog by resetting the memberToRemove state.
     * This will only close the dialog if no remove request is currently pending,
     * to prevent closing the dialog while an operation is in progress.
     */
    const closeRemoveDialog = () => {
        if (isPendingRemove) {
            return;
        }
        setMemberToRemove(null); // The selected member is reset only if no request is currently running. This closes the dialog (because `open={Boolean(memberToRemove)}` is then false).
        setRemoveError(null);
    };

    /**
     * Closes the delete group dialog by resetting the groupToDelete state.
     * This will only close the dialog if no delete request is currently pending.
     */
    const closeDeleteDialog = () => {
        if (isPendingDelete) {
            return;
        }
        setGroupToDelete(null);
        setDeleteError(null);
    };

    /**
     * Handles the confirmation of removing a member from the group.
     * It calls the removeMemberFromGroupAsync function with the selected group ID and member ID,
     * then refetches the group details to update the member list.
     * If an error occurs during removal, it sets the removeError state to display an error message.
     */
    const handleConfirmRemove = async () => {
        if (!resolvedSelectedGroupId || !memberToRemove?.memberId) {
            return;
        }

        setRemoveError(null);

        try {

            await removeMemberFromGroupAsync({
                groupId: resolvedSelectedGroupId,
                memberId: memberToRemove.memberId,
            });

            const refreshed = await refetchSelectedGroup();
            const refreshedGroup = unwrapData<Group>(refreshed.data);
            const refreshedFilteredMembers = FilterService.filterGroupMembers(refreshedGroup?.members ?? [], memberSearch);
            const lastPageIndex = Math.max(0, Math.ceil(refreshedFilteredMembers.length / pageSize) - 1);
            setPageIndex(lastPageIndex);
            setMemberToRemove(null);
            setSuccessMessage(`Mitglied aus der Gruppe entfernt: ${memberToRemove.firstName} ${memberToRemove.lastName}`);
        } catch (error) {
            setRemoveError(getErrorMessage(error));
        }
    };

    /**
     * Handles the confirmation of deleting a group.
     * Finds the next group from the filtered list, then deletes the group and selects the next one.
     * If the filtered list becomes empty, no group is selected.
     */
    const handleConfirmDeleteGroup = async () => {
        if (!resolvedSelectedGroupId) {
            return;
        }

        setDeleteError(null);

        try {
            // Determine next group ID
            const nextGroupId = determineNextSelectedGroupId(filteredGroups, resolvedSelectedGroupId);

            // Delete the group
            await deleteGroupAsync({id: resolvedSelectedGroupId});

            // Refetch the group list
            await refetchGroups();

            // Select next group or null if list empty
            setSelectedGroupId(nextGroupId);
            setPageIndex(0);
            setGroupToDelete(null);
            setSuccessMessage(`Gruppe gelöscht: ${selectedGroup?.name}`);
        } catch (error) {
            setDeleteError(getErrorMessage(error));
        }
    };

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
            <PageHeader
                title="Gruppen"
                description="Verwalten Sie die Gruppen und deren Mitglieder."
            />

            {groupError && (
                <Alert severity="error">{groupError}</Alert>
            )}

            <Box sx={{display: "flex", gap: 2, alignItems: "flex-start"}}>
                <Box
                    component="aside"
                    sx={{
                        width: 224,
                        borderRight: `1px solid ${colors.border}`,
                        pr: 2,
                        display: "flex",
                        flexDirection: "column",
                        gap: 2,
                        py: 0.5,
                    }}
                >
                    <Button variant="contained" startIcon={<AddIcon/>} size="small" color="primary" sx={{width: "100%"}}
                            onClick={() => setIsFormDialogOpen(true)}>
                        Gruppe hinzufügen
                    </Button>

                    <GroupDialog
                        dialogTitle="Neue Gruppe hinzufügen"
                        isOpen={isFormDialogOpen}
                        mode="create"
                        onClose={() => setIsFormDialogOpen(false)}
                        onSuccess={(message) => setSuccessMessage(message)}
                    />

                    <GroupDialog
                        dialogTitle="Gruppe bearbeiten"
                        isOpen={isEditDialogOpen}
                        mode="edit"
                        groupId={resolvedSelectedGroupId ?? undefined}
                        initialData={selectedGroup}
                        onClose={() => setIsEditDialogOpen(false)}
                        onSuccess={(message) => {
                            setSuccessMessage(message);
                            void refetchSelectedGroup();
                        }}
                    />

                    <SearchInput
                        variant="text"
                        placeholder="Gruppen suchen..."
                        searchFn={() => {}}
                        searchTerm={groupSearch}
                        onSearch={setGroupSearch}
                        enabled={false}
                        size="small"
                        startAdornment={
                            <InputAdornment position="start">
                                <SearchIcon fontSize="small"/>
                            </InputAdornment>
                        }
                    />

                    <Box sx={{display: "flex", flexDirection: "column", gap: 1.5}}>
                        {filteredGroups.map((group) => (
                            <GroupCard
                                key={group.id ?? group.name}
                                name={group.name ?? "-"}
                                selected={group.id === resolvedSelectedGroupId}
                                color={group.color ?? colors.primary}
                                onClick={() => {
                                    setSelectedGroupId(group.id ?? null);
                                    setPageIndex(0);
                                    setRemoveError(null);
                                    setOpenAddMembers(false);
                                    setOpenTransferMembers(false);
                                }}
                            />
                        ))}
                        {!isLoadingGroups && filteredGroups.length === 0 && (
                            <Typography variant="body2" color="text.secondary">
                                Keine Gruppen gefunden
                            </Typography>
                        )}
                    </Box>
                </Box>

                <Paper
                    sx={{
                        flex: 1,
                        p: 3,
                        borderRadius: 2,
                        bgcolor: PAPER_BACKGROUND,
                        boxShadow: 1,
                        display: "flex",
                        flexDirection: "column",
                        gap: 2,
                    }}
                >
                    <Box sx={{borderBottom: `1px solid ${colors.border}`, pb: 2}}>
                        <Box sx={{display: "flex", alignItems: "center", justifyContent: "space-between", gap: 1}}>
                            <Typography variant="h6">{selectedGroup?.name ?? "Gruppe"}</Typography>
                            <Button
                                variant="outlined"
                                size="small"
                                startIcon={<EditOutlinedIcon/>}
                                onClick={() => setIsEditDialogOpen(true)}
                                disabled={!selectedGroup || !resolvedSelectedGroupId}
                            >
                                Bearbeiten
                            </Button>
                        </Box>
                        <Typography variant="body2" color="text.secondary" sx={{mt: 0.5}}>
                            {selectedGroup?.description?.trim() || "Keine Beschreibung vorhanden."}
                        </Typography>
                    </Box>

                    {listGroupsError ? (
                        <Typography color="error">{listGroupsError}</Typography>
                    ) : hasSelectedGroup ? (
                        isLoadingSelectedGroup ? (
                            <Typography color="text.secondary">Lade Gruppenmitglieder...</Typography>
                        ) : (
                            <Box>
                                <Box sx={{
                                    display: "flex",
                                    alignItems: "center",
                                    justifyContent: "space-between",
                                    gap: 1,
                                    mb: 1
                                }}>
                                    <Typography variant="subtitle1" fontWeight={600}>
                                        Mitglieder der Gruppe
                                    </Typography>
                                    <Box sx={{display: "flex", alignItems: "center", gap: 1}}>
                                        <Button variant="contained" size="small" color="primary"
                                                onClick={() => setOpenAddMembers(true)}>
                                            Mitglied hinzufügen
                                        </Button>
                                        <Button variant="outlined" size="small"
                                                onClick={() => setOpenTransferMembers(true)}>
                                            Mitglied kopieren / verschieben
                                        </Button>
                                        <SearchInput
                                            variant="text"
                                            placeholder="Mitglied finden"
                                            searchFn={() => {}}
                                            searchTerm={memberSearch}
                                            onSearch={(searchTerm) => {
                                                setMemberSearch(searchTerm);
                                                setPageIndex(0);
                                            }}
                                            enabled={false}
                                            size="small"
                                            sx={{width: 220}}
                                            startAdornment={
                                                <InputAdornment position="start">
                                                    <SearchIcon fontSize="small"/>
                                                </InputAdornment>
                                            }
                                        />
                                    </Box>
                                </Box>
                                <GroupsTable
                                    rows={visibleMembers}
                                    onRequestRemove={(member) => {
                                        setRemoveError(null);
                                        setMemberToRemove(member);
                                    }}
                                    isRemoving={isPendingRemove}
                                    removingMemberId={memberToRemove?.memberId}
                                    count={filteredMembers.length}
                                    page={safePageIndex}
                                    rowsPerPage={pageSize}
                                    onPageChange={(p) => setPageIndex(p)}
                                    onRowsPerPageChange={(ps) => {
                                        setPageSize(ps);
                                        setPageIndex(0);
                                    }}
                                />
                            </Box>
                        )
                    ) : (
                        <Typography color="text.secondary">Bitte wählen Sie eine Gruppe aus.</Typography>
                    )}

                    <Box sx={{pt: 2}}>
                        <Divider sx={{mb: 2, borderColor: colors.border}}/>
                        <Box
                            sx={{
                                display: "flex",
                                flexWrap: "wrap",
                                alignItems: "center",
                                gap: 1.5,
                            }}
                        >
                            <Box
                                sx={{
                                    display: "flex",
                                    alignItems: "center",
                                    gap: 1,
                                    flex: "1 1 280px",
                                    minWidth: 0,
                                }}
                            >
                                <WarningAmberIcon fontSize="small" sx={{color: "text.primary", flexShrink: 0}}/>
                                <Typography variant="body2" color="text.primary" sx={{minWidth: 0}}>
                                    Vorsicht! Das Löschen der Gruppe ist endgültig und kann nicht rückgängig gemacht
                                    werden.
                                </Typography>
                            </Box>
                            <Button
                                variant="outlined"
                                size="small"
                                color="error"
                                onClick={() => setGroupToDelete(resolvedSelectedGroupId)}
                                disabled={isPendingDelete}
                                sx={{flexShrink: 0, ml: "auto"}}
                            >
                                {isPendingDelete ? "Wird gelöscht..." : "Gruppe löschen"}
                            </Button>
                        </Box>
                    </Box>
                </Paper>

                <GroupMemberDialogs
                    groupId={resolvedSelectedGroupId}
                    openAddMembers={openAddMembers}
                    openTransferMembers={openTransferMembers}
                    group={selectedGroup ?? null}
                    groups={groups}
                    onCloseAddMembers={() => setOpenAddMembers(false)}
                    onCloseTransferMembers={() => setOpenTransferMembers(false)}
                    onRefreshGroup={async () => {
                        await refetchSelectedGroup();
                    }}
                    onSuccess={(message) => setSuccessMessage(message)}
                />

                <ConfirmDialog
                    open={Boolean(memberToRemove)}
                    title="Mitglied aus Gruppe löschen?"
                    text={<>Möchten
                        Sie <HighlightedText>{memberToRemove?.firstName} {memberToRemove?.lastName}</HighlightedText> wirklich
                        löschen? Diese Aktion kann nicht rückgängig gemacht werden.</>}
                    confirmLabel="Löschen bestätigen"
                    confirmColor="error"
                    errorMessage={removeError}
                    isPending={isPendingRemove}
                    onClose={closeRemoveDialog}
                    onConfirm={handleConfirmRemove}
                />

                <ConfirmDialog
                    open={Boolean(groupToDelete)}
                    title="Gruppe löschen?"
                    text={
                        <>
                            Möchten Sie die Gruppe <HighlightedText>{selectedGroup?.name}</HighlightedText> wirklich
                            löschen?
                            {assignedMemberCount > 0 && (
                                <> Aktuell {assignedMemberCount === 1 ? "ist" : "sind"} noch <HighlightedText>{assignedMemberCount} {assignedMemberCount === 1 ? "Mitglied" : "Mitglieder"}</HighlightedText> zugewiesen.</>
                            )}{" "}
                            Diese Aktion kann nicht rückgängig gemacht werden.
                        </>
                    }
                    confirmLabel="Löschen bestätigen"
                    confirmColor="error"
                    errorMessage={deleteError}
                    isPending={isPendingDelete}
                    onClose={closeDeleteDialog}
                    onConfirm={handleConfirmDeleteGroup}
                />

                <ZSnackbar
                    open={!!successMessage}
                    message={successMessage}
                    onClose={() => setSuccessMessage(null)}
                />
            </Box>
        </Box>
    );
}
