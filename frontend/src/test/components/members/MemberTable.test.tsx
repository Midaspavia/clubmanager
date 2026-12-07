import {beforeEach, describe, expect, it, vi} from "vitest";
import {render, screen, within} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import {MembersTable} from "@/pages/members/MemberTable.tsx";
import {useMembersContext} from "@/pages/members/MemberContext";
import type {Member} from "@/api/model/member.ts";
import "@testing-library/jest-dom";

vi.mock("@/pages/members/MemberContext", () => ({
    useMembersContext: vi.fn(),
}));

/**
 * Mock member data used across all test suites.
 * Covers common edge cases:
 * - Member with all fields filled (Hans Müller)
 * - Member with null groupId and 0-prefix phone (Anna Schmidt)
 * - Member with null phone (Peter Meier)
 */
const mockMembers: Member[] = [
    {
        id: "1",
        firstName: "Hans",
        lastName: "Müller",
        email: "hans.mueller@example.com",
        phone: "+41791234567",
        birthDate: "1990-01-15",
        guardian: "active",
        groups: [{shortName: "grp1"}],
    },
    {
        id: "2",
        firstName: "Anna",
        lastName: "Schmidt",
        email: "anna.schmidt@example.com",
        phone: "0791234568",
        birthDate: "1985-06-20",
        guardian: "inactive",
        groups: [],
    },
    {
        id: "3",
        firstName: "Peter",
        lastName: "Meier",
        email: "peter.meier@example.com",
        phone: "",
        birthDate: "2000-03-10",
        guardian: "active",
        groups: [{shortName: "grp2"}],
    },
];

type MembersContextValue = ReturnType<typeof useMembersContext>;

const mockUseMembersContext = vi.mocked(useMembersContext);

function createMembersContextValue(
    members: Member[] = mockMembers,
    overrides: Partial<MembersContextValue> = {},
): MembersContextValue {
    return {
        members,
        membersById: new Map(
            members
                .filter((member) => Boolean(member.id))
                .map((member) => [member.id as string, member]),
        ),
        isLoading: false,
        isFetching: false,
        isError: false,
        error: null,
        refresh: vi.fn().mockResolvedValue(undefined),
        deleteMember: vi.fn().mockResolvedValue(undefined),
        isDeleting: false,
        page: 1,
        setPage: vi.fn(),
        totalPages: 1,
        totalElements: mockMembers.length,
        pageSize: 10,
        setPageSize: vi.fn(),
        ...overrides,
    };
}

function renderMembersTable({
                                members = mockMembers,
                                props,
                                contextOverrides,
                            }: {
    members?: Member[];
    props?: Parameters<typeof MembersTable>[0];
    contextOverrides?: Partial<MembersContextValue>;
} = {}) {
    mockUseMembersContext.mockReturnValue(createMembersContextValue(members, contextOverrides));
    return render(<MembersTable {...props} />);
}

/**
 * Test suite for the MembersTable component.
 * Covers rendering, date formatting, sorting, pagination, and the actions dropdown.
 */
describe("MembersTable", () => {
    beforeEach(() => {
        vi.clearAllMocks();
    });

    /**
     * Basic rendering tests – verifies that the table structure
     * and member data are correctly displayed.
     */
    describe("Rendering", () => {
        it("renders the table with member data", () => {
            renderMembersTable();

            expect(screen.getByText("Hans")).toBeInTheDocument();
            expect(screen.getByText("Müller")).toBeInTheDocument();
            expect(screen.getByText("Anna")).toBeInTheDocument();
            expect(screen.getByText("Schmidt")).toBeInTheDocument();
        });

        it("renders empty state when no members", () => {
            renderMembersTable({members: []});

            expect(screen.getByText("Keine Daten verfügbar.")).toBeInTheDocument();
        });

        it("renders all column headers", () => {
            renderMembersTable();

            expect(screen.getByText("Vorname")).toBeInTheDocument();
            expect(screen.getByText("Nachname")).toBeInTheDocument();
            expect(screen.getByText("Email")).toBeInTheDocument();
            expect(screen.getByText("Telefon")).toBeInTheDocument();
            expect(screen.getByText("Geburtsdatum")).toBeInTheDocument();
            expect(screen.getByText("Gruppe")).toBeInTheDocument();
        });
    });

    /**
     * Phone formatting tests – verifies that phone numbers are displayed
     */
    describe("Phone formatting", () => {
        it("formats swiss phone number with country code correctly", () => {
            renderMembersTable();

            expect(screen.getByText("+41791234567")).toBeInTheDocument();
        });

        it("formats swiss phone number with 0 prefix correctly", () => {
            renderMembersTable();

            expect(screen.getByText("0791234568")).toBeInTheDocument();
        });

        it("renders dash when phone is null", () => {
            renderMembersTable({members: [mockMembers[2]]});

            const cells = screen.getAllByText("-");
            expect(cells.length).toBeGreaterThan(0);
        });
    });

    /**
     * Date formatting tests – verifies that birth dates are displayed
     * in the Swiss date format (dd.MM.yyyy).
     */
    describe("Date formatting", () => {
        it("formats birth date in Swiss format", () => {
            renderMembersTable({members: [mockMembers[0]]});

            expect(screen.getByText("15.01.1990")).toBeInTheDocument();
        });
    });

    /**
     * Groups tests – verifies that group names are displayed correctly,
     * including handling of empty groups and multiple groups.
     */
    describe("Groups", () => {
        it("renders dash when groups is empty", () => {
            renderMembersTable({members: [mockMembers[1]]});

            const cells = screen.getAllByText("-");
            expect(cells.length).toBeGreaterThan(0);
        });

        it("renders group name when present", () => {
            renderMembersTable({members: [mockMembers[0]]});

            expect(screen.getByText("grp1")).toBeInTheDocument();
        });

        it("renders multiple group names as separate badges", () => {
            const memberWithMultipleGroups: Member = {
                ...mockMembers[0],
                groups: [
                    {shortName: "grp1"},
                    {shortName: "grp2"},
                ],
            };
            renderMembersTable({members: [memberWithMultipleGroups]});

            expect(screen.getByText("grp1")).toBeInTheDocument();
            expect(screen.getByText("grp2")).toBeInTheDocument();
        });
    });

    /**
     * Sorting tests – verifies that clicking column headers
     * sorts the table rows in ascending and descending order.
     */
    describe("Sorting", () => {
        it("sorts by first name ascending on click", async () => {
            const user = userEvent.setup();
            renderMembersTable();

            await user.click(screen.getByText("Vorname"));

            const rows = screen.getAllByRole("row").slice(1);
            expect(within(rows[0]).getByText("Anna")).toBeInTheDocument();
            expect(within(rows[1]).getByText("Hans")).toBeInTheDocument();
            expect(within(rows[2]).getByText("Peter")).toBeInTheDocument();
        });

        it("sorts by first name descending on second click", async () => {
            const user = userEvent.setup();
            renderMembersTable();

            await user.click(screen.getByText("Vorname"));
            await user.click(screen.getByText("Vorname"));

            const rows = screen.getAllByRole("row").slice(1);
            expect(within(rows[0]).getByText("Peter")).toBeInTheDocument();
            expect(within(rows[1]).getByText("Hans")).toBeInTheDocument();
            expect(within(rows[2]).getByText("Anna")).toBeInTheDocument();
        });
    });

    /**
     * Pagination tests – verifies that pagination controls
     * are correctly enabled/disabled and show accurate counts.
     */
    describe("Pagination", () => {
        it("disables previous button on first page", () => {
            renderMembersTable();

            expect(screen.getByRole("button", {name: /previous page/i})).toBeDisabled();
        });

        it("shows correct pagination info", () => {
            renderMembersTable();

            expect(screen.getByText(/1–3 von 3/)).toBeInTheDocument();
        });
    });

    /**
     * Row click and edit tests – verifies that clicking a row
     * triggers the onEditMember callback with the correct member data.
     */
    describe("Row click and edit", () => {
        it("calls onMemberAction with edit when a row is clicked", async () => {
            const user = userEvent.setup();
            const onMemberAction = vi.fn();
            renderMembersTable({props: {onMemberAction}});

            const rows = screen.getAllByRole("row").slice(1);
            await user.click(rows[0]);

            expect(onMemberAction).toHaveBeenCalledWith({type: "edit", member: mockMembers[0]});
            expect(onMemberAction).toHaveBeenCalledTimes(1);
        });

        it("calls onMemberAction with the correct member on each row click", async () => {
            const user = userEvent.setup();
            const onMemberAction = vi.fn();
            renderMembersTable({props: {onMemberAction}});

            const rows = screen.getAllByRole("row").slice(1);
            await user.click(rows[1]);

            expect(onMemberAction).toHaveBeenCalledWith({type: "edit", member: mockMembers[1]});
        });

        it("does nothing when callback is not provided", async () => {
            const user = userEvent.setup();
            renderMembersTable();

            const rows = screen.getAllByRole("row").slice(1);
            await user.click(rows[0]);

            expect(screen.getByText("Hans")).toBeInTheDocument();
        });

        it("opens delete confirmation from the row action button", async () => {
            const user = userEvent.setup();
            const onMemberAction = vi.fn();
            renderMembersTable({props: {mode: "edit-delete", onMemberAction}});

            const firstDataRow = screen.getAllByRole("row")[1];
            const actionButton = within(firstDataRow).getByRole("button", {name: "Mitglied löschen"});
            await user.click(actionButton);

            expect(screen.getByText("Mitglied löschen?")).toBeInTheDocument();
            expect(screen.getByText(/Hans Müller/)).toBeInTheDocument();
        });
    });
});
