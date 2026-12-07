/**
 * Utility functions for managing filter state storage in localStorage.
 */

/**
 * Page names whose filter state should be persisted.
 */
export const PAGE_NAMES = {
  events: 'events',
  members: 'members',
  groups: 'groups',
} as const;

/**
 * List of page names whose filter state should be persisted.
 * When a user logs out, all filter states for these pages will be cleared.
 */
const FILTER_STATE_PAGES = Object.values(PAGE_NAMES);

/**
 * Generates the localStorage key for a specific page's filter state.
 * @param pageName - The name of the page
 * @returns The localStorage key
 */
function getFilterStorageKey(pageName: string): string {
  return `page_filter_state_${pageName}`;
}

/**
 * Clears all saved filter states from localStorage.
 * This should be called on user logout to ensure filter state is not preserved across sessions.
 */
export function clearAllFilterStates(): void {
  try {
      for (const pageName of FILTER_STATE_PAGES) {
      const key = getFilterStorageKey(pageName);
      localStorage.removeItem(key);
    }
    console.log('All filter states cleared from localStorage');
  } catch (error) {
    console.warn('Failed to clear filter states from localStorage:', error);
  }
}

/**
 * Clears the filter state for a specific page.
 * @param pageName - The name of the page
 */
export function clearFilterStateForPage(pageName: string): void {
  try {
    const key = getFilterStorageKey(pageName);
    localStorage.removeItem(key);
  } catch (error) {
    console.warn(`Failed to clear filter state for page ${pageName}:`, error);
  }
}
