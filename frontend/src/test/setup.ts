// Test setup for node environment
// Add global test configuration here if needed
import '@testing-library/jest-dom';
import {vi} from 'vitest';

/**
 * Mocking the useSearchMembers hook from the mitgliederverwaltung API module.
 * This prevents actual API calls during tests and allows us to control the returned data.
 * The mutate function is mocked to be a no-op, and data is set to undefined by default.
 * Individual test suites can override this mock to provide specific data as needed.
 */
vi.mock('@/api/generated/mitgliederverwaltung.ts', () => ({
    useSearchMembers: () => ({
        mutate: vi.fn(),
        data: null,
    }),
}));
