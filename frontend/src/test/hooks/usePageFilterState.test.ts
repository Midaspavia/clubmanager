import { describe, it, expect, beforeEach, afterEach } from 'vitest';
import { renderHook, act } from '@testing-library/react';
import { usePageFilterState } from '@/hooks/usePageFilterState';

describe('usePageFilterState', () => {
    beforeEach(() => {
        localStorage.clear();
    });

    afterEach(() => {
        localStorage.clear();
    });

    describe('restoreState', () => {
        it('should restore saved state from localStorage', () => {
            const savedState = {
                searchString: 'test search',
                selectedGroups: ['group1', 'group2'],
                page: 2,
            };
            localStorage.setItem('page_filter_state_test_page', JSON.stringify(savedState));

            const { result } = renderHook(() => usePageFilterState('test_page'));

            const restored = result.current.restoreState();

            expect(restored).toEqual(savedState);
        });

        it('should return null if no state is saved', () => {
            const { result } = renderHook(() => usePageFilterState('test_page'));

            const restored = result.current.restoreState();

            expect(restored).toBeNull();
        });

        it('should handle corrupted JSON gracefully', () => {
            localStorage.setItem('page_filter_state_test_page', 'invalid json {]');

            const { result } = renderHook(() => usePageFilterState('test_page'));

            const restored = result.current.restoreState();

            expect(restored).toBeNull();
        });

        it('should use correct storage key for different page names', () => {
            const eventsState = { searchString: 'events search' };
            const membersState = { selectedGroups: ['members1'] };

            localStorage.setItem('page_filter_state_events', JSON.stringify(eventsState));
            localStorage.setItem('page_filter_state_members', JSON.stringify(membersState));

            const { result: eventsResult } = renderHook(() => usePageFilterState('events'));
            expect(eventsResult.current.restoreState()).toEqual(eventsState);

            const { result: membersResult } = renderHook(() => usePageFilterState('members'));
            expect(membersResult.current.restoreState()).toEqual(membersState);
        });

        it('should handle complex nested objects', () => {
            const complexState = {
                filters: {
                    search: 'test',
                    nested: {
                        deep: {
                            value: 'complex',
                        },
                    },
                },
                responseMap: {
                    event1: 'accepted',
                    event2: 'declined',
                },
            };
            localStorage.setItem('page_filter_state_complex', JSON.stringify(complexState));


            const { result } = renderHook(() => usePageFilterState('complex'));
            const restored = result.current.restoreState();

            expect(restored).toEqual(complexState);
        });
    });

    describe('saveState', () => {
        it('should save state to localStorage', () => {
            const stateToSave = {
                searchString: 'test search',
                selectedGroups: ['group1'],
            };

            const { result } = renderHook(() => usePageFilterState('test_page'));
            act(() => {
                result.current.saveState(stateToSave);
            });

            const savedData = localStorage.getItem('page_filter_state_test_page');
            expect(savedData).not.toBeNull();
            expect(JSON.parse(savedData as string)).toEqual(stateToSave);
        });

        it('should overwrite existing state', () => {
            const initialState = { searchString: 'initial' };
            localStorage.setItem('page_filter_state_test_page', JSON.stringify(initialState));

            const { result } = renderHook(() => usePageFilterState('test_page'));
            const newState = { searchString: 'updated' };
            act(() => {
                result.current.saveState(newState);
            });

            const savedData = localStorage.getItem('page_filter_state_test_page');
            expect(JSON.parse(savedData as string)).toEqual(newState);
        });

        it('should handle saving empty objects', () => {
            const { result } = renderHook(() => usePageFilterState('test_page'));
            act(() => {
                result.current.saveState({});
            });

            const savedData = localStorage.getItem('page_filter_state_test_page');
            expect(JSON.parse(savedData as string)).toEqual({});
        });

        it('should handle saving null values in state', () => {
            const stateWithNull = {
                searchString: 'test',
                selectedBirthdateFrom: null,
                selectedBirthdateTo: null,
            };

            const { result } = renderHook(() => usePageFilterState('test_page'));
            act(() => {
                result.current.saveState(stateWithNull);
            });

            const savedData = localStorage.getItem('page_filter_state_test_page');
            expect(JSON.parse(savedData as string)).toEqual(stateWithNull);
        });

        it('should use correct storage key for different pages', () => {
            const { result: result1 } = renderHook(() => usePageFilterState('page1'));
            const { result: result2 } = renderHook(() => usePageFilterState('page2'));

            const state1 = { data: 'page1' };
            const state2 = { data: 'page2' };

            act(() => {
                result1.current.saveState(state1);
                result2.current.saveState(state2);
            });

            // Verify each page has its own saved state
            expect(JSON.parse(localStorage.getItem('page_filter_state_page1') as string)).toEqual(state1);
            expect(JSON.parse(localStorage.getItem('page_filter_state_page2') as string)).toEqual(state2);
        });

        it('should persist state across hook instances', () => {
            const { result: result1 } = renderHook(() => usePageFilterState('test_page'));
            const stateToSave = { searchString: 'test' };
            act(() => {
                result1.current.saveState(stateToSave);
            });

            const { result: result2 } = renderHook(() => usePageFilterState('test_page'));
            const restored = result2.current.restoreState();

            expect(restored).toEqual(stateToSave);
        });

        it('should handle dates serialized as strings', () => {
            const stateWithDates = {
                birthDateFrom: '2000-01-15',
                birthDateTo: '2010-12-25',
            };

            const { result } = renderHook(() => usePageFilterState('test_page'));
            act(() => {
                result.current.saveState(stateWithDates);
            });

            const restored = result.current.restoreState();
            expect(restored?.birthDateFrom).toBe('2000-01-15');
            expect(restored?.birthDateTo).toBe('2010-12-25');
        });

        it('should handle arrays and complex structures', () => {
            const complexState = {
                selectedGroups: ['group1', 'group2', 'group3'],
                responses: {
                    event1: 'accepted',
                    event2: 'declined',
                    event3: 'accepted',
                },
                eventTypeFilters: ['TRAINING', 'COMPETITION'],
                page: 5,
            };

            const { result } = renderHook(() => usePageFilterState('test_page'));
            act(() => {
                result.current.saveState(complexState);
            });

            const restored = result.current.restoreState();
            expect(restored).toEqual(complexState);
        });
    });

    describe('integration', () => {
        it('should save and restore state in sequence', () => {
            const initialState = {
                searchString: 'test',
                page: 1,
            };

            const { result: result1 } = renderHook(() => usePageFilterState('integration_test'));
            act(() => {
                result1.current.saveState(initialState);
            });

            const { result: result2 } = renderHook(() => usePageFilterState('integration_test'));
            const restored = result2.current.restoreState();

            expect(restored).toEqual(initialState);

            const updatedState = {
                searchString: 'updated',
                page: 2,
            };
            act(() => {
                result2.current.saveState(updatedState);
            });

            const { result: result3 } = renderHook(() => usePageFilterState('integration_test'));
            const finalRestored = result3.current.restoreState();

            expect(finalRestored).toEqual(updatedState);
        });

        it('should isolate state between different pages', () => {
            const { result: result1 } = renderHook(() => usePageFilterState('page1'));
            act(() => {
                result1.current.saveState({ searchString: 'page1search' });
            });

            const { result: result2 } = renderHook(() => usePageFilterState('page2'));
            act(() => {
                result2.current.saveState({ searchString: 'page2search' });
            });

            const { result: result3 } = renderHook(() => usePageFilterState('page1'));
            const restoredPage1 = result3.current.restoreState();

            const { result: result4 } = renderHook(() => usePageFilterState('page2'));
            const restoredPage2 = result4.current.restoreState();

            expect(restoredPage1?.searchString).toBe('page1search');
            expect(restoredPage2?.searchString).toBe('page2search');
        });
    });
});
