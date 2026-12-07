import { useEffect } from "react";

export const SEARCH_DEBOUNCE_DELAY = 300;

/**
 * A custom React hook that debounces a search function, allowing it to be called after a specified delay when the input parameters change.
 * @param searchFn - The search function to be called with the debounced parameters.
 * @param params - The parameters to be passed to the search function.
 * @param delay - The debounce delay in milliseconds (default is 300ms).
 * @param enabled - A boolean to enable or disable the debounce functionality (default is true).
 */
export function useDebouncedSearch<T extends Record<string, unknown>>(
    searchFn: (params: { data: T }) => void,
    params: T,
    enabled = true,
    delay = SEARCH_DEBOUNCE_DELAY
) {
    useEffect(() => {
        if (!enabled) {
            return () => {};
        }
        const timeout = setTimeout(() => {
            searchFn({ data: params });
        }, delay);
        return () => clearTimeout(timeout);
    }, [JSON.stringify(params), delay, enabled]);
}
