import {useEffect, useMemo, useState} from "react";
import ContentCopyIcon from "@mui/icons-material/ContentCopy";
import DriveFileMoveIcon from "@mui/icons-material/DriveFileMove";
import {
    Alert,
    Box,
    Button,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    FormControl,
    FormControlLabel,
    MenuItem,
    Radio,
    RadioGroup,
    Select,
    Typography,
} from "@mui/material";
import {useQueryClient} from "@tanstack/react-query";
import type {
    AddMemberToGroupBody,
    Group,
    GroupMember,
    GroupShort,
    GroupTransferRequest,
    Member,
    MemberPage,
} from "@/api/model";
import {
    getGetGroupQueryKey,
    getListGroupsQueryKey,
    useAddMemberToGroup,
    useCopyMembersToGroup,
    useGetGroup,
    useMoveMembersToGroup,
    useSearchMembers,
} from "@/api/generated/mitgliederverwaltung";
import {getErrorMessage} from "@/utils/errorHandler";
import {unwrapData} from "@/utils/unwrapData";
import {MemberSelectionList} from "./MemberSelectionList";

interface GroupMemberDialogsProps {
    groupId: string | null;
    openAddMembers: boolean;
    openTransferMembers: boolean;
    group: Group | null;
    groups: GroupShort[];
    onCloseAddMembers: () => void;
    onCloseTransferMembers: () => void;
    onRefreshGroup: () => Promise<void> | void;
    onSuccess: (message: string) => void;
}

type TransferOperation = "copy" | "move";

/**
 * Returns the correct German singular/plural form for a member count.
 * @param count The number of members.
 * @returns "Mitglied" for one member, otherwise "Mitglieder".
 */
function getMemberCountLabel(count: number) {
    return count === 1 ? "Mitglied" : "Mitglieder";
}

/**
 * Dialog for adding existing members to the selected group.
 * @param groupId The ID of the current group.
 * @param open Whether the dialog is open.
 * @param group The current group data.
 * @param onClose Callback used to close the dialog.
 * @param onRefreshGroup Callback used to refresh the current group after a successful mutation.
 * @param onSuccess Callback used to show a success message.
 */
function AddMembersDialog({
    groupId,
    open,
    group,
    onClose,
    onRefreshGroup,
    onSuccess,
} : {
    groupId: string | null;
    open: boolean;
    group: Group | null;
    onClose: () => void;
    onRefreshGroup: () => Promise<void> | void;
    onSuccess: (message: string) => void;
}) {

    const queryClient = useQueryClient();
    const addMemberToGroupMutation = useAddMemberToGroup();

    const [selectedMembers, setSelectedMembers] = useState<Member[]>([]);
    const [error, setError] = useState<string | null>(null);
    const [isSubmitting, setIsSubmitting] = useState(false);
    const [searchMemberError, setSearchMemberError] = useState<string | null>(null);
    const [searchString, setSearchString] = useState("");

    const {mutate: searchMembersMutate, data: searchResponse, isPending: isSearching} = useSearchMembers({
        mutation: {
            onSuccess: () => {
                setSearchMemberError(null);
            },
            onError: (err) => {
                setSearchMemberError(getErrorMessage(err));
            }
        }
    });

    const existingMemberIds = useMemo(
        () => new Set((group?.members ?? []).map((member) => member.memberId).filter((id): id is string => Boolean(id))),
        [group?.members],
    );

    const searchResults = useMemo(
        () => (searchResponse as MemberPage | null | undefined)?.content ?? [],
        [searchResponse],
    );

    const availableMembers = useMemo(
        () => searchResults.filter((member) => member.id && !existingMemberIds.has(member.id)),
        [existingMemberIds, searchResults],
    );

    const selectedMemberIds = useMemo(
        () => new Set(selectedMembers.map((member) => member.id).filter((id): id is string => Boolean(id))),
        [selectedMembers],
    );

    const membersToAdd = useMemo(
        () => selectedMembers.filter((member): member is Member & {id: string} => Boolean(member.id)),
        [selectedMembers],
    );


    useEffect(() => {
        if (!open) {
            setSearchString("");
            setSelectedMembers([]);
            setError(null);
        }
    }, [open, groupId]);

    const handleToggle = (member: Member | GroupMember) => {
        const memberId = "id" in member ? member.id : undefined;

        if (!memberId || existingMemberIds.has(memberId)) {
            return;
        }

        setSelectedMembers((current) => {
            if (current.some((item) => item.id === memberId)) {
                return current.filter((item) => item.id !== memberId);
            }

            return [...current, member as Member];
        });
    };

    const handleSubmit = async () => {
        if (!groupId || !group?.name || membersToAdd.length === 0) {
            return;
        }

        setIsSubmitting(true);
        setError(null);

        try {
            await Promise.all(
                membersToAdd.map((member) =>
                    addMemberToGroupMutation.mutateAsync({
                        id: groupId,
                        data: {memberId: member.id, isGroupLeader: false} satisfies AddMemberToGroupBody,
                    }),
                ),
            );
            await queryClient.invalidateQueries({queryKey: getListGroupsQueryKey()});
            await queryClient.invalidateQueries({queryKey: getGetGroupQueryKey(groupId)});
            await Promise.resolve(onRefreshGroup());
            onSuccess(`${membersToAdd.length} ${getMemberCountLabel(membersToAdd.length)} hinzugefügt`);
            onClose();
        } catch (e) {
            setError(getErrorMessage(e));
        } finally {
            setIsSubmitting(false);
        }
    };

    const handleClose = () => {
        if (isSubmitting || addMemberToGroupMutation.isPending) {
            return;
        }
        setError(null);
        onClose();
    };

    return (
        <Dialog open={open} onClose={handleClose} fullWidth maxWidth="md">
            <DialogTitle>Mitglieder hinzufügen</DialogTitle>
            <DialogContent sx={{display: "flex", flexDirection: "column", gap: 2, pt: 1}}>
                <Typography variant="body2" color="text.secondary">
                    Suche bestehende Mitglieder und füge sie per Checkbox zur Gruppe hinzu.
                </Typography>

                {searchMemberError && (
                    <Alert severity="error" onClose={() => setSearchMemberError(null)}>
                        {searchMemberError}
                    </Alert>
                )}

                <MemberSelectionList
                    searchString={searchString}
                    onSearchChange={setSearchString}
                    members={availableMembers}
                    selectedMemberIds={selectedMemberIds}
                    onToggle={handleToggle}
                    isSearching={isSearching}
                    searchMutate={searchMembersMutate}
                />

                {error && (
                    <Typography variant="body2" color="error" role="alert">
                        {error}
                    </Typography>
                )}
            </DialogContent>
            <DialogActions>
                <Button onClick={handleClose} disabled={isSubmitting || addMemberToGroupMutation.isPending}>
                    Abbrechen
                </Button>
                <Button
                    variant="contained"
                    onClick={handleSubmit}
                    disabled={isSubmitting || addMemberToGroupMutation.isPending || membersToAdd.length === 0 || !groupId}
                >
                    {isSubmitting || addMemberToGroupMutation.isPending
                        ? "Hinzufügen..."
                        : `${membersToAdd.length} ${getMemberCountLabel(membersToAdd.length)} hinzufügen`}
                </Button>
            </DialogActions>
        </Dialog>
    );
}

/**
 * Dialog for copying or moving members from the current group to another group.
 * @param groupId The ID of the current group.
 * @param open Whether the dialog is open.
 * @param group The current group data.
 * @param groups The available groups used to select a target group.
 * @param onClose Callback used to close the dialog.
 * @param onRefreshGroup Callback used to refresh the current group after a successful mutation.
 * @param onSuccess Callback used to show a success message.
 */
function TransferMembersDialog({
    groupId,
    open,
    group,
    groups,
    onClose,
    onRefreshGroup,
    onSuccess,
}: {
    groupId: string | null;
    open: boolean;
    group: Group | null;
    groups: GroupShort[];
    onClose: () => void;
    onRefreshGroup: () => Promise<void> | void;
    onSuccess: (message: string) => void;
}) {
    const queryClient = useQueryClient();
    const copyMembersToGroupMutation = useCopyMembersToGroup();
    const moveMembersToGroupMutation = useMoveMembersToGroup();
    const [operation, setOperation] = useState<TransferOperation>("copy");
    const [targetGroupId, setTargetGroupId] = useState("");
    const [selectedMembers, setSelectedMembers] = useState<GroupMember[]>([]);
    const [error, setError] = useState<string | null>(null);

    const targetGroups = useMemo(
        () => groups.filter((candidate) => candidate.id && candidate.id !== groupId),
        [groupId, groups],
    );

    const {data: targetGroupData, error: groupErrorObj, isError: isGroupError} = useGetGroup(targetGroupId, {
        query: {enabled: open && Boolean(targetGroupId)},
    });
    const groupError = isGroupError ? getErrorMessage(groupErrorObj) : null;

    const targetGroup = useMemo(() => unwrapData<Group>(targetGroupData), [targetGroupData]);

    useEffect(() => {
        if (!open) {
            setOperation("copy");
            setTargetGroupId("");
            setSelectedMembers([]);
            setError(null);
            return;
        }

        setTargetGroupId((current) => {
            if (current && targetGroups.some((candidate) => candidate.id === current)) {
                return current;
            }
            return targetGroups[0]?.id ?? "";
        });
    }, [open, targetGroups]);

    const sourceMembers = group?.members ?? [];
    const selectedMemberIds = useMemo(
        () => new Set(selectedMembers.map((member) => member.memberId).filter((id): id is string => Boolean(id))),
        [selectedMembers],
    );

    const handleToggle = (member: GroupMember | Member) => {
        let memberId: string | undefined;

        if ("memberId" in member && member.memberId) {
            memberId = member.memberId;
        } else if ("id" in member && member.id) {
            memberId = member.id;
        }

        if (!memberId) {
            return;
        }

        setSelectedMembers((current) => {
            if (current.some((item) => item.memberId === memberId)) {
                return current.filter((item) => item.memberId !== memberId);
            }

            return [...current, member as GroupMember];
        });
    };

    const handleSubmit = async () => {
        if (!groupId || !group?.name || !targetGroupId || selectedMembers.length === 0) {
            return;
        }

        if (!targetGroup?.name) {
            setError("Zielgruppe ist ungültig.");
            return;
        }

        setError(null);

        try {
            const selectedIds = selectedMembers.map((member) => member.memberId).filter((id): id is string => Boolean(id));

            if (operation === "move") {
                await moveMembersToGroupMutation.mutateAsync({
                    id: groupId,
                    data: {memberIds: selectedIds, targetGroupId} satisfies GroupTransferRequest,
                });
            } else {
                await copyMembersToGroupMutation.mutateAsync({
                    id: groupId,
                    data: {memberIds: selectedIds, targetGroupId} satisfies GroupTransferRequest,
                });
            }

            await queryClient.invalidateQueries({queryKey: getListGroupsQueryKey()});
            await queryClient.invalidateQueries({queryKey: getGetGroupQueryKey(groupId)});
            await queryClient.invalidateQueries({queryKey: getGetGroupQueryKey(targetGroupId)});
            await Promise.resolve(onRefreshGroup());
            onSuccess(
                operation === "move"
                    ? `${selectedMembers.length} ${getMemberCountLabel(selectedMembers.length)} verschoben`
                    : `${selectedMembers.length} ${getMemberCountLabel(selectedMembers.length)} kopiert`,
            );
            onClose();
        } catch (e) {
            setError(getErrorMessage(e));
        }
    };

    const handleClose = () => {
        if (moveMembersToGroupMutation.isPending || copyMembersToGroupMutation.isPending) {
            return;
        }
        setError(null);
        onClose();
    };

    const isSubmitting = moveMembersToGroupMutation.isPending || copyMembersToGroupMutation.isPending;
    const canSubmit = Boolean(groupId && targetGroupId && selectedMembers.length > 0 && !isSubmitting);

    return (
        <Dialog open={open} onClose={handleClose} fullWidth maxWidth="md">
            <DialogTitle>Kopieren oder verschieben</DialogTitle>
            <DialogContent sx={{display: "flex", flexDirection: "column", gap: 2, pt: 1}}>
                <Typography variant="body2" color="text.secondary">
                    Wählen Sie eine Zielgruppe und markieren Sie die Mitglieder aus der aktuellen Gruppe.
                </Typography>

                {groupError && (
                    <Alert severity="error">{groupError}</Alert>
                )}

                <Box sx={{display: "flex", flexDirection: "column", gap: 1}}>
                    <Typography variant="subtitle2" fontWeight={600}>
                        Zielgruppe
                    </Typography>
                    <FormControl size="small" fullWidth>
                        <Select
                            value={targetGroupId}
                            onChange={(event) => setTargetGroupId(event.target.value)}
                            displayEmpty
                        >
                            <MenuItem value="" disabled>
                                Zielgruppe auswählen
                            </MenuItem>
                            {targetGroups.map((target) => (
                                <MenuItem key={target.id} value={target.id ?? ""}>
                                    {target.name ?? target.shortName ?? "-"}
                                </MenuItem>
                            ))}
                        </Select>
                    </FormControl>
                </Box>

                <RadioGroup row value={operation} onChange={(event) => setOperation(event.target.value as TransferOperation)}>
                    <FormControlLabel value="copy" control={<Radio/>} label="Kopieren"/>
                    <FormControlLabel value="move" control={<Radio/>} label="Verschieben"/>
                </RadioGroup>

                <MemberSelectionList
                    members={sourceMembers}
                    selectedMemberIds={selectedMemberIds}
                    onToggle={handleToggle}
                    hideSearch
                    emptyText="In dieser Gruppe sind keine Mitglieder vorhanden."
                />

                {error && (
                    <Typography variant="body2" color="error" role="alert">
                        {error}
                    </Typography>
                )}
            </DialogContent>
            <DialogActions>
                <Button onClick={handleClose} disabled={isSubmitting}>
                    Abbrechen
                </Button>
                <Button
                    variant="contained"
                    startIcon={operation === "copy" ? <ContentCopyIcon/> : <DriveFileMoveIcon/>}
                    onClick={handleSubmit}
                    disabled={!canSubmit}
                >
                    {isSubmitting
                        ? operation === "copy"
                            ? "Kopieren..."
                            : "Verschieben..."
                        : `${selectedMembers.length} ${getMemberCountLabel(selectedMembers.length)} ${operation === "copy" ? "kopieren" : "verschieben"}`}
                </Button>
            </DialogActions>
        </Dialog>
    );
}

/**
 * Renders the dialogs for adding and transferring members in the groups view.
 * @param props The dialog state and callbacks provided by the parent page.
 */
export function GroupMemberDialogs(props: GroupMemberDialogsProps) {
    return (
        <>
            <AddMembersDialog
                groupId={props.groupId}
                open={props.openAddMembers}
                group={props.group}
                onClose={props.onCloseAddMembers}
                onRefreshGroup={props.onRefreshGroup}
                onSuccess={props.onSuccess}
            />
            <TransferMembersDialog
                groupId={props.groupId}
                open={props.openTransferMembers}
                group={props.group}
                groups={props.groups}
                onClose={props.onCloseTransferMembers}
                onRefreshGroup={props.onRefreshGroup}
                onSuccess={props.onSuccess}
            />
        </>
    );
}
