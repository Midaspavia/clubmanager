import {createContext, useCallback, useContext, useMemo, useState} from "react";
import type {ReactNode} from "react";
import type {Member, MemberPage} from "@/api/model";
import {useDeleteMember, useListMembers} from "@/api/generated/mitgliederverwaltung";

/**
 * Context value type for managing member-related state and actions.
 */
type MembersContextValue = {
      members: Member[];
      membersById: Map<string, Member>;
      isLoading: boolean;
      isFetching: boolean;
    isError: boolean;
      error: unknown;
      refresh: () => Promise<unknown>;
      deleteMember: (id: string) => Promise<void>;
      isDeleting: boolean;
    page: number;
    setPage: (page: number) => void;
    pageSize: number;
    setPageSize: (size: number) => void;
    totalPages: number;
    totalElements: number;
};

/**
 * Constants for caching strategy:
 * - data is considered stale after 5 minutes
 * - garbage is collected after 10 minutes.
 */
const STALE_TIME_MINUTES = 5;
const GC_TIME_MINUTES = 10;
const MINUTES_IN_MS = 60 * 1000;

// Create a React context for managing member-related state and actions.
const MembersContext = createContext<MembersContextValue | null>(null);

/**
 * Provides member-related state and actions via `MembersContext`.
 *
 * This provider:
 * - Fetches the member list with configured React Query cache/refetch options.
 * - Derives a `members` array and a `membersById` lookup map.
 * - Exposes loading/error states from the list query.
 * - Exposes `deleteMember(id)` that deletes a member and then refreshes the list.
 * - Exposes `isDeleting` and `refresh()` for consumer components.
 *
 * @param props - Component props.
 * @param props.children - Descendant React nodes that can consume `MembersContext`.
 * @returns A `MembersContext.Provider` wrapping `children` with member data and actions.
 */
export function MembersProvider({children}: { children: ReactNode }) {
    const [page, setPage] = useState(1);
    const [pageSize, setPageSize] = useState(10);
    const {mutateAsync: deleteMemberAsync, isPending: isDeleting} = useDeleteMember();

    const {data, isLoading, isFetching, isError, error, refetch} = useListMembers(
        {page, size: pageSize},
        {
            query: {
                staleTime: STALE_TIME_MINUTES * MINUTES_IN_MS,
                gcTime: GC_TIME_MINUTES * MINUTES_IN_MS,
                refetchOnWindowFocus: false,
                refetchOnMount: false,
                // Keep previous page rows visible while the next page request is in flight.
                placeholderData: (previousData) => previousData,
            },
        }
    );

    const totalPages = (data as MemberPage | null | undefined)?.totalPages ?? 1;
    const totalElements = (data as MemberPage | null | undefined)?.totalElements ?? 0;

    // Derive the `members` array from the fetched data, defaulting to an empty array if data is unavailable.
    const members = useMemo(
        () => ((data as MemberPage | null | undefined)?.content ?? []),
        [data]
    );

      // Create a lookup map of members by their ID for efficient access, filtering out any members without an ID.
    const membersById = useMemo(
        () =>
            new Map(
                members
                    .filter((m) => Boolean(m.id))
                    .map((m) => [m.id as string, m])
            ),
        [members]
    );

    // Delete a member by ID, then refresh the member list to reflect the deletion.
    // This function is memoized with useCallback to prevent unnecessary re-creations on each render.
    const deleteMember = useCallback(
        async (id: string) => {
            await deleteMemberAsync({id});
            await refetch();
        },
        [deleteMemberAsync, refetch]
    );

    // Memoize the context value to prevent unnecessary re-renders of consumer components when unrelated state changes.
    // The context value includes the members list, lookup map, loading/error states, delete function, and refresh function.
    const value = useMemo(
        () => ({
            members,
            membersById,
            isLoading,
            isFetching,
            isError,
            error,
            deleteMember,
            isDeleting,
            page,
            setPage,
            pageSize,
            setPageSize,
            totalPages,
            totalElements,
            refresh: refetch,
        }),
        [members, membersById, isLoading, isFetching, isError, error, refetch, deleteMember, isDeleting, page, pageSize, totalPages, totalElements]
    );

    return <MembersContext.Provider value={value}>{children}</MembersContext.Provider>;
}

/**
 * Custom hook to consume the `MembersContext`.
 * Ensures that the hook is used within a `MembersProvider` and provides access to member-related state and actions.
 *
 * @returns The context value containing members, loading/error states, and actions.
 * @throws An error if the hook is used outside of a `MembersProvider`.
 */
export function useMembersContext() {
    const context = useContext(MembersContext);
    if (!context) {
        throw new Error("useMembersContext must be used inside MembersProvider");
    }
    return context;
}
