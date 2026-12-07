import {useState} from "react";
import type {GroupShort, Member} from "@/api/model";
import {Box, Stack, Typography} from "@mui/material";
import type {Theme} from "@mui/material/styles";
import {GroupSelector} from "@/pages/events/selectors/GroupSelector";
import {MemberSelector} from "@/pages/events/selectors/MemberSelector";

const sectionLabelSx = (theme: Theme) => ({
    color: theme.customColors.mutedForeground,
    fontWeight: 600,
    textTransform: "uppercase" as const,
    letterSpacing: 0.8,
    mb: 1,
    display: "block",
});

type EventInviteSectionProps = {
    initialGroupIds: string[];
    initialGroups: GroupShort[];
    initialMembers: Member[];
    formErrors: Record<string, string>;
    isOpen: boolean;
    onGroupIdsChange: (ids: string[]) => void;
    onMemberIdsChange: (ids: string[]) => void;
};

export function EventInviteSection({
    initialGroupIds,
    initialGroups,
    initialMembers,
    formErrors,
    isOpen,
    onGroupIdsChange,
    onMemberIdsChange,
}: Readonly<EventInviteSectionProps>) {
    const [selectedGroups, setSelectedGroups] = useState(initialGroups);
    const [selectedMembers, setSelectedMembers] = useState(initialMembers);
    const [groupMembersMap, setGroupMembersMap] = useState<Record<string, string[]>>({});

    const handleGroupsChange = (groups: GroupShort[], groupIds: string[]) => {
        const removedGroup = selectedGroups.find(sg => !groups.some(g => g.id === sg.id));
        setSelectedGroups(groups);
        onGroupIdsChange(groupIds);

        if (removedGroup?.id) {
            const removedGroupId = removedGroup.id;
            const removedMemberIds = groupMembersMap[removedGroupId] ?? [];
            const newMembers = selectedMembers.filter(m => !removedMemberIds.includes(m.id ?? ""));
            setSelectedMembers(newMembers);
            onMemberIdsChange(newMembers.map(m => m.id ?? "").filter(Boolean));
            setGroupMembersMap(prev => {
                const next = {...prev};
                delete next[removedGroupId];
                return next;
            });
        }
    };

    return (
        <>
            <Box>
                <Typography variant="caption" sx={sectionLabelSx}>
                    Gruppen
                </Typography>
                <Stack spacing={1.5}>
                    <GroupSelector
                        key={`groups-${isOpen ? "open" : "closed"}`}
                        value={selectedGroups}
                        initialGroupIds={initialGroupIds}
                        onGroupMembersChange={(groupId, memberIds) =>
                            setGroupMembersMap(prev => ({...prev, [groupId]: memberIds}))
                        }
                        onChange={handleGroupsChange}
                        error={!!formErrors["invitedGroupIds"]}
                        helperText={formErrors["invitedGroupIds"]}
                    />
                </Stack>
            </Box>

            <Box>
                <Typography variant="caption" sx={sectionLabelSx}>
                    Einzelne Mitglieder
                </Typography>
                <Stack spacing={1.5}>
                    <MemberSelector
                        key={`members-${isOpen ? "open" : "closed"}`}
                        value={selectedMembers}
                        onChange={(members, memberIds) => {
                            setSelectedMembers(members);
                            onMemberIdsChange(memberIds);
                        }}
                        error={!!formErrors["invitedMemberIds"]}
                        helperText={formErrors["invitedMemberIds"]}
                    />
                </Stack>
            </Box>
        </>
    );
}
