import type {ReactElement, ReactNode} from "react";
import {beforeEach, describe, expect, it, vi} from "vitest";
import {render, screen} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type {GroupShort} from "@/api/model";
import Members from "@/pages/members/Members";
import "@testing-library/jest-dom";

const {
    mockUseListGroups,
    mockDeleteMember,
    mockRefresh,
    mockMembersTable,
    mockUseUserContext,
} = vi.hoisted(() => ({
    mockUseListGroups: vi.fn(),
    mockDeleteMember: vi.fn(),
    mockRefresh: vi.fn(),
    mockMembersTable: vi.fn<(props: unknown) => ReactElement>(() => <div data-testid="members-table" />),
    mockUseUserContext: vi.fn(),
}));

vi.mock("@/api/generated/mitgliederverwaltung", () => ({
    useListGroups: () => mockUseListGroups(),
}));

vi.mock("@/context/UserContext", () => ({
    useUserContext: () => mockUseUserContext(),
}));

vi.mock("@/pages/members/MemberContext", () => ({
    MembersProvider: ({children}: {children: ReactNode}) => <>{children}</>,
    useMembersContext: () => ({
        deleteMember: mockDeleteMember,
        refresh: mockRefresh,
    }),
}));

vi.mock("@/pages/members/MemberTable.tsx", () => ({
    MembersTable: (props: unknown) => mockMembersTable(props),
}));

vi.mock("@/pages/members/MemberDialog.tsx", () => ({
    MemberDialog: ({isOpen}: {isOpen?: boolean}) =>
        isOpen ? <div data-testid="member-dialog" /> : null,
}));

vi.mock("@/components/import/CsvImportWindow", () => ({
    default: () => <div data-testid="csv-import-window" />,
}));

describe("Members", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        mockUseListGroups.mockReturnValue({data: [] as GroupShort[]});
        mockRefresh.mockResolvedValue(undefined);
        mockDeleteMember.mockResolvedValue(undefined);
    });

    it("renders trainer view without admin actions", () => {
        mockUseUserContext.mockReturnValue({
            currentUser: {role: "TRAINER"},
            role: "TRAINER",
            isAdmin: false,
            isTrainer: true,
            isMember: false,
        });

        render(<Members />);

        expect(screen.getByText("Mitglieder")).toBeInTheDocument();
        expect(screen.queryByRole("button", {name: "CSV Importieren"})).not.toBeInTheDocument();
        expect(screen.queryByRole("button", {name: "Mitglied Hinzufügen"})).not.toBeInTheDocument();
        expect(screen.queryByTestId("member-dialog")).not.toBeInTheDocument();
        expect(screen.queryByText("Mitglieder per CSV importieren")).not.toBeInTheDocument();

        expect(mockMembersTable).toHaveBeenCalledWith(expect.objectContaining({
            mode: "none",
            onMemberAction: null,
            groups: [],
        }));
    });

    it("shows admin controls and wires table actions", async () => {
        const user = userEvent.setup();
        mockUseUserContext.mockReturnValue({
            currentUser: {role: "ADMIN"},
            role: "ADMIN",
            isAdmin: true,
            isTrainer: false,
            isMember: false,
        });

        render(<Members />);

        expect(screen.getByRole("button", {name: "CSV Importieren"})).toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Mitglied Hinzufügen"})).toBeInTheDocument();

        expect(mockMembersTable).toHaveBeenCalledWith(expect.objectContaining({
            mode: "edit-delete",
            onMemberAction: expect.any(Function),
            groups: [],
        }));

        await user.click(screen.getByRole("button", {name: "Mitglied Hinzufügen"}));
        expect(await screen.findByTestId("member-dialog")).toBeInTheDocument();

        await user.click(screen.getByRole("button", {name: "CSV Importieren"}));
        expect(await screen.findByText("Mitglieder per CSV importieren")).toBeInTheDocument();
    });
});