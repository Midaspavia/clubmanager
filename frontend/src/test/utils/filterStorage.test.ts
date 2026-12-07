import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest';
import { clearAllFilterStates, clearFilterStateForPage } from '@/utils/filterStorage';

describe('filterStorage', () => {
    beforeEach(() => {
        localStorage.clear();
        vi.clearAllMocks();
    });

    afterEach(() => {
        localStorage.clear();
    });

    describe('clearAllFilterStates', () => {
        it('should clear filter states for all pages', () => {
            localStorage.setItem('page_filter_state_events', JSON.stringify({ searchString: 'test' }));
            localStorage.setItem('page_filter_state_members', JSON.stringify({ selectedGroups: ['group1'] }));
            localStorage.setItem('page_filter_state_groups', JSON.stringify({ groupSearch: 'search' }));

            expect(localStorage.getItem('page_filter_state_events')).not.toBeNull();
            expect(localStorage.getItem('page_filter_state_members')).not.toBeNull();
            expect(localStorage.getItem('page_filter_state_groups')).not.toBeNull();

            clearAllFilterStates();

            expect(localStorage.getItem('page_filter_state_events')).toBeNull();
            expect(localStorage.getItem('page_filter_state_members')).toBeNull();
            expect(localStorage.getItem('page_filter_state_groups')).toBeNull();
        });

        it('should not throw error if localStorage is empty', () => {
            expect(() => clearAllFilterStates()).not.toThrow();
        });

        it('should handle partial filter states', () => {
            localStorage.setItem('page_filter_state_events', JSON.stringify({ searchString: 'test' }));
            localStorage.setItem('page_filter_state_groups', JSON.stringify({ groupSearch: 'search' }));

            clearAllFilterStates();

            expect(localStorage.getItem('page_filter_state_events')).toBeNull();
            expect(localStorage.getItem('page_filter_state_members')).toBeNull();
            expect(localStorage.getItem('page_filter_state_groups')).toBeNull();
        });

        it('should not clear other localStorage items', () => {
            localStorage.setItem('page_filter_state_events', JSON.stringify({ searchString: 'test' }));
            localStorage.setItem('other_key', 'other_value');
            localStorage.setItem('another_key', 'another_value');

            clearAllFilterStates();

            expect(localStorage.getItem('page_filter_state_events')).toBeNull();
            expect(localStorage.getItem('other_key')).toBe('other_value');
            expect(localStorage.getItem('another_key')).toBe('another_value');
        });

        it('should catch and log errors gracefully', () => {
            const consoleWarnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {});
            const removeItemSpy = vi.spyOn(Storage.prototype, 'removeItem').mockImplementation(() => {
                throw new Error('Storage error');
            });

            expect(() => clearAllFilterStates()).not.toThrow();

            expect(consoleWarnSpy).toHaveBeenCalled();

            consoleWarnSpy.mockRestore();
            removeItemSpy.mockRestore();
        });
    });

    describe('clearFilterStateForPage', () => {
        it('should clear filter state for a specific page', () => {
            localStorage.setItem('page_filter_state_events', JSON.stringify({ searchString: 'test' }));
            localStorage.setItem('page_filter_state_members', JSON.stringify({ selectedGroups: ['group1'] }));

            expect(localStorage.getItem('page_filter_state_events')).not.toBeNull();
            expect(localStorage.getItem('page_filter_state_members')).not.toBeNull();

            clearFilterStateForPage('events');

            expect(localStorage.getItem('page_filter_state_events')).toBeNull();
            expect(localStorage.getItem('page_filter_state_members')).not.toBeNull();
        });

        it('should clear filter state for members page', () => {
            localStorage.setItem('page_filter_state_members', JSON.stringify({ searchString: 'test' }));

            clearFilterStateForPage('members');

            expect(localStorage.getItem('page_filter_state_members')).toBeNull();
        });

        it('should clear filter state for groups page', () => {
            localStorage.setItem('page_filter_state_groups', JSON.stringify({ groupSearch: 'test' }));

            clearFilterStateForPage('groups');

            expect(localStorage.getItem('page_filter_state_groups')).toBeNull();
        });

        it('should not throw error if page state does not exist', () => {
            expect(() => clearFilterStateForPage('events')).not.toThrow();
            expect(localStorage.getItem('page_filter_state_events')).toBeNull();
        });

        it('should handle custom page names', () => {
            localStorage.setItem('page_filter_state_custom', JSON.stringify({ data: 'test' }));

            clearFilterStateForPage('custom');

            expect(localStorage.getItem('page_filter_state_custom')).toBeNull();
        });

        it('should not clear other pages when clearing one specific page', () => {
            localStorage.setItem('page_filter_state_events', JSON.stringify({ searchString: 'test1' }));
            localStorage.setItem('page_filter_state_members', JSON.stringify({ searchString: 'test2' }));
            localStorage.setItem('page_filter_state_groups', JSON.stringify({ searchString: 'test3' }));

            clearFilterStateForPage('members');

            expect(localStorage.getItem('page_filter_state_events')).not.toBeNull();
            expect(localStorage.getItem('page_filter_state_members')).toBeNull();
            expect(localStorage.getItem('page_filter_state_groups')).not.toBeNull();
        });

        it('should catch and log errors gracefully', () => {
            // Setup: Mock localStorage.removeItem to throw error
            const consoleWarnSpy = vi.spyOn(console, 'warn').mockImplementation(() => {});
            const removeItemSpy = vi.spyOn(Storage.prototype, 'removeItem').mockImplementation(() => {
                throw new Error('Storage error');
            });

            expect(() => clearFilterStateForPage('events')).not.toThrow();

            expect(consoleWarnSpy).toHaveBeenCalled();

            consoleWarnSpy.mockRestore();
            removeItemSpy.mockRestore();
        });
    });
});
