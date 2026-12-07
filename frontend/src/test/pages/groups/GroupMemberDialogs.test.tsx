import {beforeEach, describe, expect, it, vi} from "vitest";
import {render, screen, within, waitFor} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type {Group, GroupMember, GroupShort, MemberPage} from "@/api/model";

const {
    mockInvalidateQueries,
    mockAddMemberToGroup,
    mockCopyMembersToGroup,
    mockMoveMembersToGroup,
    mockSearchMembersMutate,
    mockUseGetGroup,
    mockUseSearchMembers,
    mockUseDebouncedSearch,
    mockGetErrorMessage,
} = vi.hoisted(() => ({
    mockInvalidateQueries: vi.fn(),
    mockAddMemberToGroup: vi.fn(),
    mockCopyMembersToGroup: vi.fn(),
    mockMoveMembersToGroup: vi.fn(),
    mockSearchMembersMutate: vi.fn(),
    mockUseGetGroup: vi.fn(),
    mockUseSearchMembers: vi.fn(),
    mockUseAddMemberToGroup: vi.fn(),
    mockUseCopyMembersToGroup: vi.fn(),
    mockUseMoveMembersToGroup: vi.fn(),
    mockUseDebouncedSearch: vi.fn(),
    mockGetErrorMessage: vi.fn(() => "Fehler beim Speichern"),
}));

vi.mock("@tanstack/react-query", () => ({
    useQueryClient: () => ({
        invalidateQueries: mockInvalidateQueries,
    }),
}));

vi.mock("@/api/generated/mitgliederverwaltung", () => ({
    getGetGroupQueryKey: (id: string) => [`${ROUTES.GROUPS}/${id}`],
    getListGroupsQueryKey: () => [ROUTES.GROUPS],
    useAddMemberToGroup: () => ({
        mutateAsync: mockAddMemberToGroup,
        isPending: false,
    }),
    useCopyMembersToGroup: () => ({
        mutateAsync: mockCopyMembersToGroup,
        isPending: false,
    }),
    useGetGroup: (id: string) => mockUseGetGroup(id),
    useMoveMembersToGroup: () => ({
        mutateAsync: mockMoveMembersToGroup,
        isPending: false,
    }),
    useSearchMembers: () => mockUseSearchMembers(),
}));

vi.mock("@/lib/utils", () => ({
    useDebouncedSearch: mockUseDebouncedSearch,
    formatBirthDate: (value: string | null | undefined) => value ?? "-",
}));

vi.mock("@/lib/errorHandler", () => ({
    getErrorMessage: mockGetErrorMessage,
}));

import {GroupMemberDialogs} from "@/pages/groups/GroupMemberDialogs";
import {ROUTES} from "@/data/routes.ts";

const currentGroupId = "group-1";
const targetGroupAId = "group-2";
const targetGroupBId = "group-3";

const currentGroup: Group = {
    name: "Current Group",
    shortName: "CUR",
    members: [
        {
            memberId: "existing-1",
            firstName: "Existing",
            lastName: "Member",
            email: "existing@example.com",
            birthDate: "2000-01-01",
        } as GroupMember,
    ],
};

const targetGroupA: Group = {
    name: "Target Group A",
    shortName: "TGA",
    members: [],
};

const targetGroupB: Group = {
    name: "Target Group B",
    shortName: "TGB",
    members: [],
};

const groups: GroupShort[] = [
    {id: currentGroupId, name: currentGroup.name, shortName: currentGroup.shortName},
    {id: targetGroupAId, name: targetGroupA.name, shortName: targetGroupA.shortName},
    {id: targetGroupBId, name: targetGroupB.name, shortName: targetGroupB.shortName},
];

const searchMembersResponse = {
    content: [
        {
            id: "eligible-1",
            firstName: "Eligible",
            lastName: "Member",
            email: "eligible@example.com",
            birthDate: "2001-02-03",
        },
        {
            id: "eligible-2",
            firstName: "Second",
            lastName: "Member",
            email: "second@example.com",
            birthDate: "2002-03-04",
        },
        {
            id: "existing-1",
            firstName: "Existing",
            lastName: "Member",
            email: "existing@example.com",
            birthDate: "2000-01-01",
        },
    ],
    pageNumber: 1,
    pageSize: 50,
    totalElements: 2,
    totalPages: 1,
} satisfies MemberPage;

const currentGroupTransferMembers: GroupMember[] = [
    {
        memberId: "source-1",
        firstName: "Source",
        lastName: "One",
        email: "source.one@example.com",
        birthDate: "2005-05-05",
    } as GroupMember,
];

function renderAddMembersDialog(onCloseAddMembers = vi.fn(), onRefreshGroup = vi.fn().mockResolvedValue(undefined), onSuccess = vi.fn()) {
    render(
        <GroupMemberDialogs
            groupId={currentGroupId}
            openAddMembers
            openTransferMembers={false}
            group={currentGroup}
            groups={groups}
            onCloseAddMembers={onCloseAddMembers}
            onCloseTransferMembers={vi.fn()}
            onRefreshGroup={onRefreshGroup}
            onSuccess={onSuccess}
        />,
    );

    return {onCloseAddMembers, onRefreshGroup, onSuccess};
}

describe("GroupMemberDialogs", () => {
    beforeEach(() => {
        vi.clearAllMocks();

        mockUseDebouncedSearch.mockImplementation(() => undefined);
        mockUseSearchMembers.mockReturnValue({
            mutate: mockSearchMembersMutate,
            data: searchMembersResponse,
            isPending: false,
        });
        mockUseGetGroup.mockImplementation((id: string) => {
            const responseMap: Record<string, Group> = {
                [targetGroupAId]: targetGroupA,
                [targetGroupBId]: targetGroupB,
            };

            const groupData = responseMap[id];
            return {data: groupData ? {data: groupData} : undefined};
        });
    });

    it("adds only selectable members with the OpenAPI add-member endpoint", async () => {
        const user = userEvent.setup();
        const {onCloseAddMembers, onRefreshGroup, onSuccess} = renderAddMembersDialog();

        expect(screen.getByRole("dialog", {name: "Mitglieder hinzufügen"})).toBeInTheDocument();
        expect(screen.getByText("Eligible Member")).toBeInTheDocument();
        expect(screen.queryByText("Existing Member")).not.toBeInTheDocument();

        await user.click(screen.getByText("Eligible Member"));
        await user.click(screen.getByRole("button", {name: /1 Mitglied hinzufügen/}));

        await waitFor(() => {
            expect(mockAddMemberToGroup).toHaveBeenCalledWith({
                id: currentGroupId,
                data: {
                    memberId: "eligible-1",
                    isGroupLeader: false,
                },
            });
        });

        expect(mockInvalidateQueries).toHaveBeenCalledWith({queryKey: [ROUTES.GROUPS]});
        expect(mockInvalidateQueries).toHaveBeenCalledWith({queryKey: [`${ROUTES.GROUPS}/${currentGroupId}`]});
        expect(onRefreshGroup).toHaveBeenCalled();
        expect(onSuccess).toHaveBeenCalledWith("1 Mitglied hinzugefügt");
        expect(onCloseAddMembers).toHaveBeenCalled();
    });

    it("uses plural labels when adding two members", async () => {
        const user = userEvent.setup();
        const {onCloseAddMembers, onRefreshGroup, onSuccess} = renderAddMembersDialog();

        await user.click(screen.getByText("Eligible Member"));
        await user.click(screen.getByText("Second Member"));
        expect(screen.getByRole("button", {name: /2 Mitglieder hinzufügen/})).toBeEnabled();
        await user.click(screen.getByRole("button", {name: /2 Mitglieder hinzufügen/}));

        await waitFor(() => {
            expect(mockAddMemberToGroup).toHaveBeenCalledTimes(2);
            expect(mockAddMemberToGroup).toHaveBeenCalledWith({
                id: currentGroupId,
                data: {
                    memberId: "eligible-1",
                    isGroupLeader: false,
                },
            });
            expect(mockAddMemberToGroup).toHaveBeenCalledWith({
                id: currentGroupId,
                data: {
                    memberId: "eligible-2",
                    isGroupLeader: false,
                },
            });
        });

        expect(onRefreshGroup).toHaveBeenCalled();
        expect(onSuccess).toHaveBeenCalledWith("2 Mitglieder hinzugefügt");
        expect(onCloseAddMembers).toHaveBeenCalled();
    });

    it.each([
        {operation: "copy" as const, buttonLabel: "1 Mitglied kopieren", mutation: mockCopyMembersToGroup, success: "1 Mitglied kopiert"},
        {operation: "move" as const, buttonLabel: "1 Mitglied verschieben", mutation: mockMoveMembersToGroup, success: "1 Mitglied verschoben"},
    ])("uses the %s OpenAPI endpoint for transfer and hides the current group in the target list", async ({operation, buttonLabel, mutation, success}) => {
        const user = userEvent.setup();
        const onCloseTransferMembers = vi.fn();
        const onRefreshGroup = vi.fn().mockResolvedValue(undefined);
        const onSuccess = vi.fn();
        const transferGroup: Group = {
            ...currentGroup,
            members: currentGroupTransferMembers,
        };

        render(
            <GroupMemberDialogs
                groupId={currentGroupId}
                openAddMembers={false}
                openTransferMembers
                group={transferGroup}
                groups={groups}
                onCloseAddMembers={vi.fn()}
                onCloseTransferMembers={onCloseTransferMembers}
                onRefreshGroup={onRefreshGroup}
                onSuccess={onSuccess}
            />,
        );

        expect(screen.getByRole("dialog", {name: "Kopieren oder verschieben"})).toBeInTheDocument();
        expect(screen.getByText("Source One")).toBeInTheDocument();

        await user.click(screen.getByRole("combobox"));

        const listbox = await screen.findByRole("listbox");
        expect(within(listbox).getByRole("option", {name: "Target Group A"})).toBeInTheDocument();
        expect(within(listbox).getByRole("option", {name: "Target Group B"})).toBeInTheDocument();
        expect(within(listbox).queryByRole("option", {name: "Current Group"})).not.toBeInTheDocument();

        await user.click(within(listbox).getByRole("option", {name: "Target Group A"}));

        if (operation === "move") {
            await user.click(screen.getByLabelText("Verschieben"));
        }

        await user.click(screen.getByText("Source One"));
        await user.click(screen.getByRole("button", {name: buttonLabel}));

        await waitFor(() => {
            expect(mutation).toHaveBeenCalledWith({
                id: currentGroupId,
                data: {
                    memberIds: ["source-1"],
                    targetGroupId: targetGroupAId,
                },
            });
        });

        expect(mockInvalidateQueries).toHaveBeenCalledWith({queryKey: [ROUTES.GROUPS]});
        expect(mockInvalidateQueries).toHaveBeenCalledWith({queryKey: [`${ROUTES.GROUPS}/${currentGroupId}`]});
        expect(mockInvalidateQueries).toHaveBeenCalledWith({queryKey: [`${ROUTES.GROUPS}/${targetGroupAId}`]});
        expect(onRefreshGroup).toHaveBeenCalled();
        expect(onSuccess).toHaveBeenCalledWith(success);
        expect(onCloseTransferMembers).toHaveBeenCalled();
    });
});
