import type { GroupMember, GroupShort, Member, MemberPage, SearchRequest } from "@/api/model";

/**
 * Centralized helper for member table filtering.
 *
 * This service keeps all filter-related decisions in one place so the table can
 * reuse the same rules for three use cases:
 * - creating the backend search payload
 * - deciding which rows are currently shown
 * - determining the CSV export filename
 */
export class FilterService {
    private static normalizeOptionalValue(value?: string | null): string | undefined {
        return value?.trim() || undefined;
    }

    /**
     * Filters groups by name using a case-insensitive contains match.
     */
    static filterGroups(groups: GroupShort[], searchValue: string): GroupShort[] {
        const normalized = searchValue.trim().toLowerCase();
        if (!normalized) {
            return groups;
        }
        return groups.filter((group) => (group.name ?? "").toLowerCase().includes(normalized));
    }

    /**
     * Filters group members by name, email, phone, or birth date.
     */
    static filterGroupMembers(members: GroupMember[], searchValue: string): GroupMember[] {
        const normalized = searchValue.trim().toLowerCase();
        if (!normalized) {
            return members;
        }
        return members.filter((member) => {
            const name = `${member.firstName ?? ""} ${member.lastName ?? ""}`.toLowerCase();
            const haystack = [name, member.email ?? "", member.phone ?? "", member.birthDate ?? ""]
                .join(" ")
                .toLowerCase();
            return haystack.includes(normalized);
        });
    }

    /**
     * Extracts filtered members and total count from a paginated backend response.
     */
    static extractFilteredResponse(searchResponse: unknown): {
        filteredMembers: Member[];
        filteredTotalElements: number;
    } {
        const page = searchResponse as MemberPage | null | undefined;
        return {
            filteredMembers: page?.content ?? [],
            filteredTotalElements: page?.totalElements ?? 0,
        };
    }

    /**
     * Builds the backend request object from the current UI filter state.
     *
     * Returns `undefined` when no filter is active so callers can skip filtering
     * endpoints or pass no request body to export APIs.
     */
    static buildSearchRequest(
        searchValue: string,
        selectedGroups: string[],
        birthDateFrom?: string | null,
        birthDateTo?: string | null,
    ): SearchRequest | undefined {
        const groups = selectedGroups.filter((g) => g && g !== "all");
        const searchString = this.normalizeOptionalValue(searchValue);
        const birthDateFromValue = this.normalizeOptionalValue(birthDateFrom);
        const birthDateToValue = this.normalizeOptionalValue(birthDateTo);
        if (!searchString && groups.length === 0 && !birthDateFromValue && !birthDateToValue) {
            return undefined;
        }
        return {searchString, groups, birthDateFrom: birthDateFromValue, birthDateTo: birthDateToValue};
    }

    /**
     * Indicates whether at least one filter (search text, group, or birth date range) is active.
     */
    static hasActiveFilters(
        searchValue: string,
        selectedGroups: string[],
        birthDateFrom?: string | null,
        birthDateTo?: string | null,
    ): boolean {
        return Boolean(this.buildSearchRequest(searchValue, selectedGroups, birthDateFrom, birthDateTo));
    }

    /**
     * Resolves the row set to render in the table.
     *
     * Without active filters, the original server-provided member list is used.
     * With active filters, the latest filtered result is used. If no filtered
     * result is available yet, an empty list is returned to avoid stale content.
     */
    static getDisplayedMembers(
        baseMembers: Member[],
        filteredMembers: Member[] | null,
        searchValue: string,
        selectedGroups: string[],
        birthDateFrom?: string | null,
        birthDateTo?: string | null,
    ): Member[] {
        if (!this.hasActiveFilters(searchValue, selectedGroups, birthDateFrom, birthDateTo)) {
            return baseMembers;
        }
        return filteredMembers ?? [];
    }
}
