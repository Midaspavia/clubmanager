import {type ReactNode, useEffect, useState} from "react"
import {Navigate, useLocation} from "react-router-dom"
import {
	clearAuthTokens,
	getAccessToken,
	isAccessTokenExpired,
	refreshAuthTokens,
} from "@/api/axiosInstance"
import {ROUTES} from "@/data/routes.ts";

type ProtectedRouteProps = {
	children: ReactNode
}

export default function ProtectedRoute({children}: ProtectedRouteProps) {
	const [isAuthorized, setIsAuthorized] = useState<boolean | null>(null)
	const location = useLocation()

	useEffect(() => {
		const authorize = async () => {
			const accessToken = getAccessToken()
			if (!accessToken) {
				setIsAuthorized(false)
				return
			}

			if (!isAccessTokenExpired(accessToken)) {
				setIsAuthorized(true)
				return
			}

			const refreshed = await refreshAuthTokens()
			if (!refreshed) {
				clearAuthTokens()
			}
			setIsAuthorized(refreshed)
		}

		authorize().catch(() => {
			clearAuthTokens()
			setIsAuthorized(false)
		})
	}, [])

	if (isAuthorized === null) {
		return null
	}

	if (!isAuthorized) {
		const redirectUrl = `${location.pathname}${location.search}`
		return <Navigate to={`${ROUTES.LOGIN}?redirect=${encodeURIComponent(redirectUrl)}`} replace/>
	}

	return <>{children}</>
}
