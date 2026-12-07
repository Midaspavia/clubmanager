import {createContext, useContext, useEffect, useMemo, useState} from "react"
import type {ReactNode} from "react"
import {AUTH_TOKENS_CHANGED_EVENT, type CurrentUser, getCurrentUser} from "@/api/axiosInstance"

export const ROLE_ADMIN = "ADMIN"
export const ROLE_TRAINER = "TRAINER"
export const ROLE_MEMBER = "MEMBER"
export const ROLE_NONE = "NONE"

type UserContextValue = {
	currentUser: CurrentUser | null
	role: string | null
    isUser: boolean
	isAdmin: boolean
	isTrainer: boolean
	isMember: boolean
}

const UserContext = createContext<UserContextValue | null>(null)

/**
 * Provides user authentication state and role information to the component tree.
 * 
 * Listens for authentication token changes to update the current user information accordingly.
 * 
 * The context value includes the current user object, their role, and boolean flags for common roles (admin, trainer, member). 
 */
export function UserProvider({children}: {children: ReactNode}) {

    // State to hold the current user information, initialized from the current authentication token
	const [currentUser, setCurrentUser] = useState<CurrentUser | null>(() => getCurrentUser())

    // Effect to listen for changes in authentication tokens and update the current user information
	useEffect(() => {
		if (globalThis.window === undefined) {
			return undefined
		}

		const handleAuthChange = () => {
			setCurrentUser(getCurrentUser())
		}

		globalThis.window.addEventListener(AUTH_TOKENS_CHANGED_EVENT, handleAuthChange)

		return () => globalThis.window.removeEventListener(AUTH_TOKENS_CHANGED_EVENT, handleAuthChange)

	}, [])

    // Memoize the user's role to avoid unnecessary recalculations on re-renders
	const role = useMemo(() => {
		const value = currentUser?.role

		return typeof value === "string" ? value : null

	}, [currentUser])

    // Memoize the context value to optimize performance and prevent unnecessary re-renders of consuming components
	const contextValue = useMemo(
		() => ({
			currentUser,
			role,
			isAdmin: role === ROLE_ADMIN,
			isTrainer: role === ROLE_TRAINER,
			isMember: role === ROLE_MEMBER,
			isUser: !!currentUser && role !== ROLE_NONE,
		}),
		[currentUser, role],
	)

	return <UserContext.Provider value={contextValue}>{children}</UserContext.Provider>
}

/**
 * Custom hook to access the UserContext.
 * 
 * It ensures that the hook is used within a UserProvider and
 * provides the current user information and role-based flags to consuming components.
 * 
 * If the hook is used outside of a UserProvider, it throws an error to alert developers of the incorrect usage.
 */
export function useUserContext() {
	const context = useContext(UserContext)
	if (!context) {
		throw new Error("useUserContext must be used inside UserProvider")
	}
	return context
}
