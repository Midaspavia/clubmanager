import {beforeEach, describe, expect, it, vi} from "vitest";
import {render, screen} from "@testing-library/react";
import userEvent from "@testing-library/user-event";
import type {EventPage} from "@/api/model/eventPage";
import Events from "@/pages/events/Events";
import "@testing-library/jest-dom";
import {ROUTES} from "@/data/routes.ts";

const {
    mockUseListEvents,
    mockUseUserContext,
    mockUseGetEvent,
    mockUseDeleteEvent,
    mockUseSetEventParticipation,
    mockUseSearchEvents,
    mockUseListGroups,
    mockUseNavigate,
    mockUseParams,
} = vi.hoisted(() => ({
    mockUseListEvents: vi.fn(),
    mockUseUserContext: vi.fn(),
    mockUseGetEvent: vi.fn(),
    mockUseDeleteEvent: vi.fn(),
    mockUseSetEventParticipation: vi.fn(),
    mockUseSearchEvents: vi.fn(),
    mockUseListGroups: vi.fn(),
    mockUseNavigate: vi.fn(),
    mockUseParams: vi.fn(),
}));

vi.mock("@/api/generated/mitgliederverwaltung", () => ({
    useListEvents: () => mockUseListEvents(),
    useGetEvent: () => mockUseGetEvent(),
    useDeleteEvent: () => mockUseDeleteEvent(),
    useSetEventParticipation: () => mockUseSetEventParticipation(),
    useSearchEvents: () => mockUseSearchEvents(),
    useListGroups: () => mockUseListGroups(),
}));

vi.mock("@/context/UserContext", () => ({
    useUserContext: () => mockUseUserContext(),
}));

vi.mock("react-router-dom", async () => {
    const actual = await vi.importActual("react-router-dom");
    return {
        ...actual,
        useNavigate: () => mockUseNavigate(),
        useParams: () => mockUseParams(),
    };
});

vi.mock("@/pages/events/EventDetailsView", () => ({
    default: () => <div data-testid="event-details-view">EventDetailsView</div>,
}));

vi.mock("@/pages/events/dialog/EventDialog", () => ({
    EventDialog: vi.fn(() => null),
}));

const eventPageFixture: EventPage = {
    content: [
        {
            id: "event-1",
            name: "Fruehjahrstraining",
            date: "2026-05-12",
            startTime: "18:30:00",
            location: {name: "Sporthalle"},
            invitedGroups: [{id: "group-1", name: "UE21M"}],
            myParticipation: "open",
            statistics: {
                accepted: 8,
                declined: 2,
                open: 5,
            },
        },
    ],
    pageNumber: 1,
    pageSize: 10,
    totalElements: 1,
    totalPages: 1,
};

function renderEventsAsRole(role: "ADMIN" | "USER") {
    mockUseUserContext.mockReturnValue({
        role,
        currentUser: {role, userId: "member-1"},
        isAdmin: role === "ADMIN",
        isTrainer: false,
        isMember: role !== "ADMIN",
    });
    mockUseListEvents.mockReturnValue({
        data: eventPageFixture,
        isLoading: false,
        refetch: vi.fn(),
    });
    mockUseGetEvent.mockReturnValue({
        data: null,
        isLoading: false,
        refetch: vi.fn(),
    });

    return render(<Events/>);
}

describe("Events", () => {
    beforeEach(() => {
        vi.clearAllMocks();
        mockUseNavigate.mockReturnValue(vi.fn());
        mockUseParams.mockReturnValue({});
        mockUseDeleteEvent.mockReturnValue({mutateAsync: vi.fn(), isPending: false});
        mockUseSetEventParticipation.mockReturnValue({mutateAsync: vi.fn(), isPending: false});
        mockUseSearchEvents.mockReturnValue({ mutate: vi.fn(), data: null, isPending: false });
        mockUseListGroups.mockReturnValue({ data: null, isLoading: false });
    });

    it("shows admin actions and statistics for admin users", () => {
        renderEventsAsRole("ADMIN");

        expect(screen.getByRole("button", {name: "Event hinzufügen"})).toBeInTheDocument();
        expect(screen.getByText("Teilnehmer-Statistik")).toBeInTheDocument();
        expect(screen.getByText("Aktionen")).toBeInTheDocument();
        expect(screen.getByLabelText("Event löschen")).toBeInTheDocument();
        expect(screen.getByText("Verwalte Vereinsveranstaltungen, verfolge Teilnahmen und plane Termine.")).toBeInTheDocument();
        expect(screen.getByText("Alle Gruppen")).toBeInTheDocument();
    });

    it("hides admin only controls for normal users while keeping own response", () => {
        renderEventsAsRole("USER");

        expect(screen.queryByRole("button", {name: "Event hinzufügen"})).not.toBeInTheDocument();
        expect(screen.queryByText("Teilnehmer-Statistik")).not.toBeInTheDocument();
        expect(screen.queryByText("Aktionen")).not.toBeInTheDocument();
        expect(screen.queryByLabelText("Event löschen")).not.toBeInTheDocument();
        expect(screen.queryByText("Alle Gruppen")).not.toBeInTheDocument();

        expect(screen.getByText("Meine Rückmeldung")).toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Zusage"})).toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Absage"})).toBeInTheDocument();
        expect(screen.getByText("Hier findest du alle anstehenden Termine und kannst deine Teilnahme bestätigen")).toBeInTheDocument();
    });

    it("switches to detail view when a row is clicked", async () => {
        const user = userEvent.setup();
        const mockNavigate = vi.fn();
        mockUseNavigate.mockReturnValue(mockNavigate);

        renderEventsAsRole("USER");

        await user.click(screen.getByText("Fruehjahrstraining"));

        // After clicking, navigate should be called with the event ID
        expect(mockNavigate).toHaveBeenCalledWith(`${ROUTES.EVENTS}/event-1`);
    });

    it("does not open detail view when toggling own response", async () => {
        const user = userEvent.setup();
        renderEventsAsRole("USER");

        await user.click(screen.getByRole("button", {name: "Absage"}));

        expect(screen.queryByTestId("event-details-view")).not.toBeInTheDocument();
        expect(screen.getByRole("button", {name: "Absage"})).toHaveAttribute("aria-pressed", "true");
    });

    it("renders empty state", () => {

        mockUseUserContext.mockReturnValue({
            currentUser: {role: "USER"},
            role: "USER",
            isAdmin: false,
            isTrainer: false,
            isMember: true,
        });

        mockUseListEvents.mockReturnValue({
            data: {
                ...eventPageFixture,
                content: [],
                totalElements: 0,
            },
            isLoading: false,
        });

        render(<Events/>);

        expect(screen.getByText("Keine Events vorhanden")).toBeInTheDocument();
    });

    it("renders loading state", () => {
        mockUseUserContext.mockReturnValue({
            currentUser: {role: "ADMIN"},
            role: "ADMIN",
            isAdmin: true,
            isTrainer: false,
            isMember: false,
        });
        mockUseListEvents.mockReturnValue({
            data: null,
            isLoading: true,
        });

        render(<Events/>);

        expect(screen.getByRole("progressbar")).toBeInTheDocument();
    });
});
