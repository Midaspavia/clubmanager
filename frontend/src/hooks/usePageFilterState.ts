import { useRef } from 'react';

/**
 * Generic hook for persisting and restoring filter/search state per page.
 * Automatically saves state to localStorage whenever it changes after initial mount.
 *
 * Usage:
 * const { restoreState, saveState } = usePageFilterState('page-name');
 *
 * // Call restoreState on mount to restore from localStorage
 * useEffect(() => {
 *   const state = restoreState();
 *   if (state) {
 *     setSearchString(state.searchString);
 *     // ... restore other state
 *   }
 * }, []);
 *
 * // Call saveState whenever filters change (after restoration)
 * useEffect(() => {
 *   if (initialized) {
 *     saveState({
 *       searchString,
 *       selectedGroups,
 *     });
 *   }
 * }, [searchString, selectedGroups]);
 */
export function usePageFilterState<T extends Record<string, any>>(
  pageName: string,
): { restoreState: () => T | null; saveState: (state: T) => void } {
  const storageKeyRef = useRef(`page_filter_state_${pageName}`);

  // Restore state from localStorage
  const restoreState = (): T | null => {
    try {
      const stored = localStorage.getItem(storageKeyRef.current);
      if (stored) {
        return JSON.parse(stored) as T;
      }
    } catch (error) {
      console.warn(`Failed to restore filter state for ${pageName}:`, error);
    }
    return null;
  };

  // Save state to localStorage
  const saveState = (state: T): void => {
    try {
      localStorage.setItem(storageKeyRef.current, JSON.stringify(state));
    } catch (error) {
      console.warn(`Failed to save filter state for ${pageName}:`, error);
    }
  };

  return { restoreState, saveState };
}
