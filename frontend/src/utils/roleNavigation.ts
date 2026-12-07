/**
 * Utility function to determine the landing path based on the user's role.
 * This is used in the RoleProtectedRoute component to redirect users to an appropriate page if they try to access a route they don't have permission for.
 *
 * @param role
 * @returns
 */
import {ROLE_ADMIN, ROLE_MEMBER, ROLE_TRAINER} from "@/context/UserContext"
import {ROUTES} from "@/data/routes.ts";

export const getRoleLandingPath = (role: unknown): string => {
    const normalizedRole = typeof role === "string" ? role : null

    if (normalizedRole === ROLE_ADMIN) {
        return ROUTES.MEMBERS
    }
    if (normalizedRole === ROLE_TRAINER) {
        return ROUTES.GROUPS
    }
    if (normalizedRole === ROLE_MEMBER) {
        return ROUTES.EVENTS
    }
    return "/"
}
