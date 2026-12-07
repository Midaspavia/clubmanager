import type {ReactNode} from "react"
import {Navigate} from "react-router-dom"
import {useUserContext} from "@/context/UserContext"
import {getRoleLandingPath} from "@/utils/roleNavigation"

/**
 * Props for the `RoleProtectedRoute` component
 */
type RoleProtectedRouteProps = {
	allowedRoles: readonly string[]
	children: ReactNode
	fallbackPath?: string
}

/**
 * The `RoleProtectedRoute` component checks if the current user's role is included in the `allowedRoles` prop.
 * If the user's role is not allowed, it redirects to the specified `fallbackPath` (defaulting to "/").
 * If the user's role is allowed, it renders the child components.
 */
export default function RoleProtectedRoute({
	allowedRoles,
	children,
	fallbackPath,
}: RoleProtectedRouteProps) {

    // Access the current user's role from the UserContext
	const {role} = useUserContext()

	const resolvedFallbackPath = fallbackPath ?? getRoleLandingPath(role)

	if (!role || !allowedRoles.includes(role)) {
		return <Navigate to={resolvedFallbackPath} replace/>
	}

	return <>{children}</>
}
