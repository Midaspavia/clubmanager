import { useState, useEffect } from "react";
import { usePageFilterState } from "./usePageFilterState";

/**
 * Custom hook that manages filter state restoration and persistence.
 * - On mount: restores saved filter state from localStorage via the callback
 * - On change: automatically persists filter state changes (only after restoration completes)
 *
 * The hook internally handles the initialization phase to prevent unnecessary saves during mount.
 *
 * @param pageName - The page identifier for localStorage
 * @param filterState - The current filter state values (object that will be serialized)
 * @param onStateChange - Callback to update filter state with restored values
 *
 * @example
 * useFilterStateRestoration(PAGE_NAMES.members, {
 *   searchString,
 *   selectedGroups,
 * }, (updates) => {
 *   if (updates.searchString !== undefined) setSearchString(updates.searchString);
 *   if (updates.selectedGroups !== undefined) setSelectedGroups(updates.selectedGroups);
 * });
 */
export function useFilterStateRestoration<T extends Record<string, unknown>>(
    pageName: string,
    filterState: T,
    onStateChange: (updates: Partial<T>) => void,
): void {
    const [isInitialized, setIsInitialized] = useState(false);
    const { restoreState, saveState } = usePageFilterState(pageName);

    // Restore filter state on mount (only once)
    useEffect(() => {
        const savedState = restoreState();
        if (savedState) {
            const updates = Object.keys(filterState).reduce((acc, key) => {
                if (key in savedState) {
                    acc[key as keyof T] = savedState[key];
                }
                return acc;
            }, {} as Partial<T>);
            onStateChange(updates);
        }
        setIsInitialized(true);
    }, []);

    // Save filter state whenever filters change (after initialization to avoid save-restore cycle)
    useEffect(() => {
        if (isInitialized) {
            saveState(filterState);
        }
    }, [isInitialized, filterState, saveState]);
}
