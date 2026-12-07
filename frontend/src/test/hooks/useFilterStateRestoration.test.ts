import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { renderHook, act } from '@testing-library/react';
import { useFilterStateRestoration } from '@/hooks/useFilterStateRestoration';

/* eslint-disable  @typescript-eslint/no-explicit-any */
describe('useFilterStateRestoration', () => {
    beforeEach(() => {
        localStorage.clear();
    });

    afterEach(() => {
        localStorage.clear();
    });

    it('should restore saved state from localStorage on mount', () => {
        const savedState = {
            searchString: 'test search',
            selectedGroups: ['group1', 'group2'],
        };
        localStorage.setItem('page_filter_state_test_page', JSON.stringify(savedState));

        const onStateChange = (updates: any) => {
            expect(updates.searchString).toBe('test search');
            expect(updates.selectedGroups).toEqual(['group1', 'group2']);
        };

        renderHook(() =>
            useFilterStateRestoration('test_page', { searchString: '', selectedGroups: [] }, onStateChange)
        );
    });

    it('should save filter state changes after initialization', () => {
        const { rerender } = renderHook(
            ({ filterState }) =>
                useFilterStateRestoration('test_page', filterState, () => {}),
            {
                initialProps: {
                    filterState: { searchString: '', selectedGroups: [] as string[] },
                },
            }
        );

        act(() => {
            rerender({
                filterState: { searchString: 'new search', selectedGroups: ['group1'] },
            });
        });

        const saved = localStorage.getItem('page_filter_state_test_page');
        expect(saved).not.toBeNull();
        const parsed = JSON.parse(saved!);
        expect(parsed.searchString).toBe('new search');
        expect(parsed.selectedGroups).toEqual(['group1']);
    });

    it('should only call onStateChange once on mount for restoration', () => {
        const savedState = {
            searchString: 'saved search',
            selectedGroups: ['group1'],
        };
        localStorage.setItem('page_filter_state_test_page', JSON.stringify(savedState));

        let callCount = 0;
        const onStateChange = () => {
            callCount++;
        };

        renderHook(() =>
            useFilterStateRestoration('test_page', { searchString: '', selectedGroups: [] }, onStateChange)
        );

        expect(callCount).toBe(1);
    });

    it('should handle complex nested filter state', () => {
        const savedState = {
            searchString: 'test',
            selectedGroups: ['group1', 'group2'],
            filters: {
                dateFrom: '2000-01-01',
                dateTo: '2030-12-31',
            },
            pagination: {
                page: 2,
                limit: 20,
            },
        };
        localStorage.setItem('page_filter_state_complex', JSON.stringify(savedState));

        let restoredUpdates: any = null;
        const onStateChange = (updates: any) => {
            restoredUpdates = updates;
        };

        renderHook(() =>
            useFilterStateRestoration(
                'complex',
                {
                    searchString: '',
                    selectedGroups: [],
                    filters: { dateFrom: '', dateTo: '' },
                    pagination: { page: 1, limit: 10 },
                },
                onStateChange
            )
        );

        expect(restoredUpdates.searchString).toBe('test');
        expect(restoredUpdates.filters).toEqual({ dateFrom: '2000-01-01', dateTo: '2030-12-31' });
    });

    it('should only restore keys that exist in filter state', () => {
        const savedState = {
            searchString: 'test',
            selectedGroups: ['group1'],
            extraKey: 'should not be restored',
        };
        localStorage.setItem('page_filter_state_test_page', JSON.stringify(savedState));

        let restoredUpdates: any = null;
        const onStateChange = (updates: any) => {
            restoredUpdates = updates;
        };

        renderHook(() =>
            useFilterStateRestoration('test_page', { searchString: '', selectedGroups: [] }, onStateChange)
        );

        expect(restoredUpdates.searchString).toBe('test');
        expect(restoredUpdates.selectedGroups).toEqual(['group1']);
        expect(restoredUpdates.extraKey).toBeUndefined();
    });

    it('should handle partial saved state', () => {
        const savedState = {
            searchString: 'partial search',
        };
        localStorage.setItem('page_filter_state_test_page', JSON.stringify(savedState));

        let restoredUpdates: any = null;
        const onStateChange = (updates: any) => {
            restoredUpdates = updates;
        };

        renderHook(() =>
            useFilterStateRestoration('test_page', { searchString: '', selectedGroups: [] }, onStateChange)
        );

        expect(restoredUpdates.searchString).toBe('partial search');
        expect(restoredUpdates.selectedGroups).toBeUndefined();
    });

    it('should persist multiple state changes sequentially', () => {
        const onStateChange = () => {};

        const { rerender } = renderHook(
            ({ filterState }) =>
                useFilterStateRestoration('test_page', filterState, onStateChange),
            { initialProps: { filterState: { search: '' } } }
        );

        act(() => {
            rerender({ filterState: { search: 'first change' } });
        });

        let saved = localStorage.getItem('page_filter_state_test_page');
        expect(JSON.parse(saved!).search).toBe('first change');

        act(() => {
            rerender({ filterState: { search: 'second change' } });
        });

        saved = localStorage.getItem('page_filter_state_test_page');
        expect(JSON.parse(saved!).search).toBe('second change');
    });

    it('should work with multiple pages independently', () => {
        const onStateChange = () => {};

        const { rerender: rerender1 } = renderHook(
            ({ filterState }) =>
                useFilterStateRestoration('page1', filterState, onStateChange),
            { initialProps: { filterState: { search: '' } } }
        );

        const { rerender: rerender2 } = renderHook(
            ({ filterState }) =>
                useFilterStateRestoration('page2', filterState, onStateChange),
            { initialProps: { filterState: { search: '' } } }
        );

        act(() => {
            rerender1({ filterState: { search: 'page1 search' } });
        });

        act(() => {
            rerender2({ filterState: { search: 'page2 search' } });
        });

        const saved1 = JSON.parse(localStorage.getItem('page_filter_state_page1')!);
        const saved2 = JSON.parse(localStorage.getItem('page_filter_state_page2')!);

        expect(saved1.search).toBe('page1 search');
        expect(saved2.search).toBe('page2 search');
    });


    it('should handle state with null and undefined values', () => {
        const savedState = {
            searchString: null,
            selectedGroups: undefined,
            active: true,
        };
        localStorage.setItem('page_filter_state_test_page', JSON.stringify(savedState));

        let restoredUpdates: any = null;
        const onStateChange = (updates: any) => {
            restoredUpdates = updates;
        };

        renderHook(() =>
            useFilterStateRestoration(
                'test_page',
                { searchString: '', selectedGroups: [], active: false },
                onStateChange
            )
        );

        expect(restoredUpdates.searchString).toBeNull();
        expect(restoredUpdates.active).toBe(true);
    });
});
