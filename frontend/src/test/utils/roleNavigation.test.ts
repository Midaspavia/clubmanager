import { describe, it, expect } from 'vitest';
import { getRoleLandingPath } from '@/utils/roleNavigation';
import {
    ROLE_ADMIN,
    ROLE_TRAINER,
    ROLE_MEMBER,
} from '@/context/UserContext';
import {ROUTES} from "@/data/routes.ts";

describe('roleNavigation', () => {
    describe('getRoleLandingPath', () => {
        it(`should return ${ROUTES.MEMBERS} for admin role`, () => {
            const result = getRoleLandingPath(ROLE_ADMIN);
            expect(result).toBe(ROUTES.MEMBERS);
        });

        it(`should return ${ROUTES.GROUPS} for trainer role`, () => {
            const result = getRoleLandingPath(ROLE_TRAINER);
            expect(result).toBe(ROUTES.GROUPS);
        });

        it(`should return ${ROUTES.EVENTS} for member role`, () => {
            const result = getRoleLandingPath(ROLE_MEMBER);
            expect(result).toBe(ROUTES.EVENTS);
        });

        it('should return / for unknown string role', () => {
            const result = getRoleLandingPath('UNKNOWN_ROLE');
            expect(result).toBe('/');
        });

        it('should return / for null input', () => {
            const result = getRoleLandingPath(null);
            expect(result).toBe('/');
        });

        it('should return / for undefined input', () => {
            const result = getRoleLandingPath(undefined);
            expect(result).toBe('/');
        });

        it('should return / for empty string', () => {
            const result = getRoleLandingPath('');
            expect(result).toBe('/');
        });
    });
});
