import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import { renderHook, act } from '@testing-library/react';
import { useDebouncedSearch, SEARCH_DEBOUNCE_DELAY } from '@/hooks/useDebouncedSearch';

describe('useDebouncedSearch', () => {
    beforeEach(() => {
        vi.clearAllTimers();
        vi.useFakeTimers();
    });

    afterEach(() => {
        vi.runOnlyPendingTimers();
        vi.useRealTimers();
    });

    it('should debounce search function calls', () => {
        const searchFn = vi.fn();
        const params = { query: 'test' };

        renderHook(() => useDebouncedSearch(searchFn, params));

        expect(searchFn).not.toHaveBeenCalled();

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);

        expect(searchFn).toHaveBeenCalledOnce();
        expect(searchFn).toHaveBeenCalledWith({ data: params });
    });

    it('should use custom debounce delay', () => {
        const searchFn = vi.fn();
        const params = { query: 'test' };
        const customDelay = 500;

        renderHook(() => useDebouncedSearch(searchFn, params, true, customDelay));

        vi.advanceTimersByTime(customDelay - 1);
        expect(searchFn).not.toHaveBeenCalled();

        vi.advanceTimersByTime(1);
        expect(searchFn).toHaveBeenCalledOnce();
    });

    it('should cancel previous timeout when params change', () => {
        const searchFn = vi.fn();
        const { rerender } = renderHook(
            ({ params }) => useDebouncedSearch(searchFn, params),
            { initialProps: { params: { query: 'test1' } } }
        );

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY - 1);
        expect(searchFn).not.toHaveBeenCalled();

        act(() => {
            rerender({ params: { query: 'test2' } });
        });

        vi.advanceTimersByTime(1);
        expect(searchFn).not.toHaveBeenCalled();

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);
        expect(searchFn).toHaveBeenCalledOnce();
        expect(searchFn).toHaveBeenCalledWith({ data: { query: 'test2' } });
    });

    it('should not call search function when disabled', () => {
        const searchFn = vi.fn();
        const params = { query: 'test' };

        renderHook(() => useDebouncedSearch(searchFn, params, false));

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);
        expect(searchFn).not.toHaveBeenCalled();
    });

    it('should clear timeout on unmount', () => {
        const searchFn = vi.fn();
        const params = { query: 'test' };

        const { unmount } = renderHook(() => useDebouncedSearch(searchFn, params));

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY / 2);
        unmount();

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);
        expect(searchFn).not.toHaveBeenCalled();
    });

    it('should handle complex parameter objects', () => {
        const searchFn = vi.fn();
        const params = {
            query: 'search term',
            filters: {
                category: 'all',
                date: '2026-06-03',
            },
            pagination: {
                page: 1,
                limit: 10,
            },
        };

        renderHook(() => useDebouncedSearch(searchFn, params));

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);

        expect(searchFn).toHaveBeenCalledWith({ data: params });
    });

    it('should debounce multiple parameter changes', () => {
        const searchFn = vi.fn();
        const { rerender } = renderHook(
            ({ params }) => useDebouncedSearch(searchFn, params),
            { initialProps: { params: { query: 'test1' } } }
        );

        // First change
        act(() => {
            rerender({ params: { query: 'test2' } });
        });
        vi.advanceTimersByTime(100);

        // Second change before debounce expires
        act(() => {
            rerender({ params: { query: 'test3' } });
        });
        vi.advanceTimersByTime(100);

        // Third change
        act(() => {
            rerender({ params: { query: 'test4' } });
        });

        expect(searchFn).not.toHaveBeenCalled();

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);

        // Should only call once with the last params
        expect(searchFn).toHaveBeenCalledOnce();
        expect(searchFn).toHaveBeenCalledWith({ data: { query: 'test4' } });
    });

    it('should handle empty parameter object', () => {
        const searchFn = vi.fn();
        const params = {};

        renderHook(() => useDebouncedSearch(searchFn, params));

        vi.advanceTimersByTime(SEARCH_DEBOUNCE_DELAY);

        expect(searchFn).toHaveBeenCalledWith({ data: {} });
    });
});
