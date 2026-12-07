import { describe, it, expect } from 'vitest';
import { FilterService } from '@/utils/filter';
import type { GroupShort, GroupMember, Member, MemberPage } from '@/api/model';

describe('FilterService', () => {
    describe('filterGroups', () => {
        const testGroups: GroupShort[] = [
            { name: 'Trainers Circle' },
            { name: 'Advanced Athletes' },
            { name: 'Beginners Group' },
            { name: 'Special Events' },
        ];

        it('should return all groups when search value is empty', () => {
            const result = FilterService.filterGroups(testGroups, '');
            expect(result).toHaveLength(4);
            expect(result).toEqual(testGroups);
        });

        it('should filter groups by case-insensitive partial match', () => {
            const result = FilterService.filterGroups(testGroups, 'trainer');
            expect(result).toHaveLength(1);
            expect(result[0].name).toBe('Trainers Circle');
        });

        it('should filter groups with uppercase search', () => {
            const result = FilterService.filterGroups(testGroups, 'ADVANCED');
            expect(result).toHaveLength(1);
            expect(result[0].name).toBe('Advanced Athletes');
        });

        it('should handle partial matches', () => {
            const result = FilterService.filterGroups(testGroups, 'group');
            expect(result).toHaveLength(1);
            expect(result[0].name).toBe('Beginners Group');
        });

        it('should return empty array when no matches found', () => {
            const result = FilterService.filterGroups(testGroups, 'nonexistent');
            expect(result).toHaveLength(0);
        });

        it('should handle whitespace-only search', () => {
            const result = FilterService.filterGroups(testGroups, '   ');
            expect(result).toHaveLength(4);
        });
    });

    describe('filterGroupMembers', () => {
        const testMembers: GroupMember[] = [
            {
                firstName: 'John',
                lastName: 'Doe',
                email: 'john@example.com',
                phone: '+41791234567',
                birthDate: '1990-05-15',
            },
            {
                firstName: 'Jane',
                lastName: 'Smith',
                email: 'jane@example.com',
                phone: '+41799876543',
                birthDate: '1995-03-20',
            },
            {
                firstName: 'Bob',
                lastName: 'Johnson',
                email: 'bob@example.com',
                phone: '+41798765432',
                birthDate: '1988-07-10',
            },
        ];

        it('should return all members when search value is empty', () => {
            const result = FilterService.filterGroupMembers(testMembers, '');
            expect(result).toHaveLength(3);
        });

        it('should filter members by first name', () => {
            const result = FilterService.filterGroupMembers(testMembers, 'john');
            expect(result).toHaveLength(2); // John Doe and Johnson
        });

        it('should filter members by last name', () => {
            const result = FilterService.filterGroupMembers(testMembers, 'smith');
            expect(result).toHaveLength(1);
            expect(result[0].lastName).toBe('Smith');
        });

        it('should filter members by email', () => {
            const result = FilterService.filterGroupMembers(testMembers, 'jane@example');
            expect(result).toHaveLength(1);
            expect(result[0].firstName).toBe('Jane');
        });

        it('should filter members by phone', () => {
            const result = FilterService.filterGroupMembers(testMembers, '41791234567');
            expect(result).toHaveLength(1);
            expect(result[0].firstName).toBe('John');
        });

        it('should filter members by birth date', () => {
            const result = FilterService.filterGroupMembers(testMembers, '1995-03');
            expect(result).toHaveLength(1);
            expect(result[0].firstName).toBe('Jane');
        });

        it('should be case-insensitive', () => {
            const result = FilterService.filterGroupMembers(testMembers, 'JOHN');
            expect(result).toHaveLength(2);
        });

        it('should handle whitespace-only search', () => {
            const result = FilterService.filterGroupMembers(testMembers, '   ');
            expect(result).toHaveLength(3);
        });

        it('should search across multiple fields', () => {
            const result = FilterService.filterGroupMembers(testMembers, 'doe');
            expect(result).toHaveLength(1);
            expect(result[0].firstName).toBe('John');
        });
    });

    describe('extractFilteredResponse', () => {
        it('should extract members and total count from valid response', () => {
            const response: MemberPage = {
                content: [
                    { id: '1', firstName: 'John' } as Member,
                    { id: '2', firstName: 'Jane' } as Member,
                ],
                totalElements: 2,
                pageNumber: 0,
                pageSize: 10,
                totalPages: 1,
            };
            const result = FilterService.extractFilteredResponse(response);
            expect(result.filteredMembers).toHaveLength(2);
            expect(result.filteredTotalElements).toBe(2);
        });

        it('should return empty arrays for null response', () => {
            const result = FilterService.extractFilteredResponse(null);
            expect(result.filteredMembers).toEqual([]);
            expect(result.filteredTotalElements).toBe(0);
        });

        it('should return empty arrays for undefined response', () => {
            const result = FilterService.extractFilteredResponse(undefined);
            expect(result.filteredMembers).toEqual([]);
            expect(result.filteredTotalElements).toBe(0);
        });

        it('should handle response with empty content', () => {
            const response: MemberPage = {
                content: [],
                totalElements: 0,
                totalPages: 0,
                pageNumber: 0,
                pageSize: 10,
            };
            const result = FilterService.extractFilteredResponse(response);
            expect(result.filteredMembers).toEqual([]);
            expect(result.filteredTotalElements).toBe(0);
        });

        it('should handle response with missing content property', () => {
            const response = { totalElements: 5 } as MemberPage;
            const result = FilterService.extractFilteredResponse(response);
            expect(result.filteredMembers).toEqual([]);
            expect(result.filteredTotalElements).toBe(5);
        });

        it('should handle response with missing totalElements property', () => {
            const response = {
                content: [{ id: '1' } as Member],
            } as MemberPage;
            const result = FilterService.extractFilteredResponse(response);
            expect(result.filteredMembers).toHaveLength(1);
            expect(result.filteredTotalElements).toBe(0);
        });
    });

    describe('buildSearchRequest', () => {
        it('should return undefined when no filters are active', () => {
            const result = FilterService.buildSearchRequest('', [], undefined, undefined);
            expect(result).toBeUndefined();
        });

        it('should return search request with search string only', () => {
            const result = FilterService.buildSearchRequest('john', [], undefined, undefined);
            expect(result).toEqual({
                searchString: 'john',
                groups: [],
                birthDateFrom: undefined,
                birthDateTo: undefined,
            });
        });

        it('should return search request with selected groups', () => {
            const result = FilterService.buildSearchRequest('', ['group1', 'group2'], undefined, undefined);
            expect(result).toEqual({
                searchString: undefined,
                groups: ['group1', 'group2'],
                birthDateFrom: undefined,
                birthDateTo: undefined,
            });
        });

        it('should filter out "all" group option', () => {
            const result = FilterService.buildSearchRequest('', ['all', 'group1'], undefined, undefined);
            expect(result?.groups).toEqual(['group1']);
        });

        it('should return search request with birth date range', () => {
            const result = FilterService.buildSearchRequest('', [], '1990-01-01', '2000-12-31');
            expect(result).toEqual({
                searchString: undefined,
                groups: [],
                birthDateFrom: '1990-01-01',
                birthDateTo: '2000-12-31',
            });
        });

        it('should ignore null and empty string dates', () => {
            const result = FilterService.buildSearchRequest('', [], null, '');
            expect(result).toBeUndefined();
        });

        it('should trim whitespace from search string', () => {
            const result = FilterService.buildSearchRequest('  search  ', [], undefined, undefined);
            expect(result?.searchString).toBe('search');
        });

        it('should return undefined for whitespace-only search', () => {
            const result = FilterService.buildSearchRequest('   ', [], undefined, undefined);
            expect(result).toBeUndefined();
        });

        it('should combine all active filters', () => {
            const result = FilterService.buildSearchRequest(
                'john',
                ['group1', 'group2'],
                '1990-01-01',
                '2000-12-31'
            );
            expect(result).toEqual({
                searchString: 'john',
                groups: ['group1', 'group2'],
                birthDateFrom: '1990-01-01',
                birthDateTo: '2000-12-31',
            });
        });
    });

    describe('hasActiveFilters', () => {
        it('should return false when no filters are active', () => {
            const result = FilterService.hasActiveFilters('', [], undefined, undefined);
            expect(result).toBe(false);
        });

        it('should return true when search string is active', () => {
            const result = FilterService.hasActiveFilters('search', [], undefined, undefined);
            expect(result).toBe(true);
        });

        it('should return true when groups are selected', () => {
            const result = FilterService.hasActiveFilters('', ['group1'], undefined, undefined);
            expect(result).toBe(true);
        });

        it('should return true when birth date range is set', () => {
            const result = FilterService.hasActiveFilters('', [], '1990-01-01', undefined);
            expect(result).toBe(true);
        });

        it('should ignore "all" group option', () => {
            const result = FilterService.hasActiveFilters('', ['all'], undefined, undefined);
            expect(result).toBe(false);
        });

        it('should return false for whitespace-only search', () => {
            const result = FilterService.hasActiveFilters('   ', [], undefined, undefined);
            expect(result).toBe(false);
        });
    });

    describe('getDisplayedMembers', () => {
        const baseMembers: Member[] = [
            { id: '1', firstName: 'John' } as Member,
            { id: '2', firstName: 'Jane' } as Member,
            { id: '3', firstName: 'Bob' } as Member,
        ];

        const filteredMembers: Member[] = [
            { id: '1', firstName: 'John' } as Member,
        ];

        it('should return base members when no filters are active', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                filteredMembers,
                '',
                [],
                undefined,
                undefined
            );
            expect(result).toEqual(baseMembers);
            expect(result).toHaveLength(3);
        });

        it('should return filtered members when search is active', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                filteredMembers,
                'john',
                [],
                undefined,
                undefined
            );
            expect(result).toEqual(filteredMembers);
            expect(result).toHaveLength(1);
        });

        it('should return empty array when filters are active but no filtered members available', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                null,
                'search',
                [],
                undefined,
                undefined
            );
            expect(result).toEqual([]);
        });

        it('should return filtered members when group filter is active', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                filteredMembers,
                '',
                ['group1'],
                undefined,
                undefined
            );
            expect(result).toEqual(filteredMembers);
        });

        it('should return base members when only "all" group is selected', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                filteredMembers,
                '',
                ['all'],
                undefined,
                undefined
            );
            expect(result).toEqual(baseMembers);
        });

        it('should return filtered members when birth date range filter is active', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                filteredMembers,
                '',
                [],
                '1990-01-01',
                undefined
            );
            expect(result).toEqual(filteredMembers);
        });

        it('should use filtered members when multiple filters are active', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                filteredMembers,
                'search',
                ['group1'],
                '1990-01-01',
                '2000-12-31'
            );
            expect(result).toEqual(filteredMembers);
        });

        it('should return empty array when filters active but filtered members is null', () => {
            const result = FilterService.getDisplayedMembers(
                baseMembers,
                null,
                '',
                ['group1'],
                undefined,
                undefined
            );
            expect(result).toEqual([]);
        });
    });
});
