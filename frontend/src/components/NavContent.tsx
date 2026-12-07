import {Link} from "react-router-dom"
import {styleMerge} from "@/utils/style"
import {clearAuthTokens, getRefreshToken} from "@/api/axiosInstance"
import {useLogout} from "@/api/generated/mitgliederverwaltung"
import {Avatar, Button} from "@mui/material"
import Logout from "@mui/icons-material/Logout"
import People from "@mui/icons-material/People"
import type {SvgIconComponent} from "@mui/icons-material"
import {useUserContext} from "@/context/UserContext"
import {clearAllFilterStates} from "@/utils/filterStorage"
import {ROUTES} from "@/data/routes.ts";

/**
 * Interface representing a navigation item in the admin console.
 * - `icon`: A Icon representing the icon to be displayed for the navigation item.
 * - `label`: A string representing the label of the navigation item.
 * - `href`: A string representing the URL path to navigate to when the item is clicked.
 */
export interface NavItem {
    readonly icon: SvgIconComponent
    readonly label: string
    readonly href: string
}

/**
 * Props for the `NavContent` component, which includes an array of navigation items and the current path.
 * - `navItems`: An array of navigation items, each containing an icon, label, and href.
 * - `currentPath`: A string representing the current path, used to determine which navigation item is active.
 */
interface NavContentProps {
    readonly navItems: readonly NavItem[]
    readonly currentPath: string
}

/**
 * The `NavContent` component renders the navigation content for the admin console.
 * It displays a list of navigation items, each with an icon and label,
 * and highlights the currently active item based on the `currentPath` prop.
 */
export function NavContent({navItems, currentPath}: NavContentProps) {
    const {mutateAsync: logoutAsync} = useLogout()
    const {currentUser, role, isUser} = useUserContext()
    const userName = currentUser?.userFullName || "Benutzer"
    const userInitial = userName.charAt(0).toUpperCase()
    const userRole = role || ""

    const handleLogout = async () => {
        const refreshToken = getRefreshToken()
        if (refreshToken) {
            try {
                await logoutAsync({
                    data: {
                        refreshToken
                    }
                })
            } catch (error) {
                console.error('Logout request failed:', error)
            }
        }
        // Clear all saved filter states before logging out
        clearAllFilterStates()
        clearAuthTokens()
        globalThis.location.href = ROUTES.LOGIN
    }

    function renderNavItem(item: NavItem) {
        const isActive = currentPath === item.href
        return (
            <li key={item.href}>
                <Link
                    to={item.href}
                    className={styleMerge(
                        "flex items-center gap-3 rounded-lg px-3 py-2 text-sm font-medium transition-colors hover:bg-muted hover:text-foreground",
                        isActive
                            ? "bg-primary text-primary-foreground hover:bg-primary/90 hover:text-primary-foreground"
                            : "text-muted-foreground"
                    )}
                >
                    <item.icon sx={{fontSize: 16}}/>
                    {item.label}
                </Link>
            </li>
        )
    }

    function renderAvatar() {
        return (
            <div className="flex items-center gap-3 rounded-lg p-3">
                <Avatar
                    sx={{
                        width: 36,
                        height: 36,
                        fontSize: "0.875rem",
                        bgcolor: "var(--primary)",
                        color: "var(--primary-foreground)",
                    }}
                >
                    {userInitial}
                </Avatar>
                <div className="flex flex-col overflow-hidden">
                    <span className="truncate text-sm font-medium">{userName}</span>
                    <span className="truncate text-xs text-muted-foreground">
                        {userRole}
                    </span>
                </div>
            </div>
        );
    }

    return (
        <div className="flex h-full flex-col">
            <div className="flex h-16 items-center gap-2 border-b px-6">
                <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-primary/10 text-primary">
                    <People sx={{fontSize: 20}}/>
                </div>
                <div className="flex flex-col">
                    <span className="font-bold leading-none">Vereinsportal</span>
                    {role === "ADMIN" && <span className="text-xs text-muted-foreground">Admin Konsole</span>}
                    {role === "TRAINER" && <span className="text-xs text-muted-foreground">Trainer Konsole</span>}
                </div>
            </div>
            <nav className="flex-1 overflow-y-auto px-4 py-4">
                <ul className="space-y-1">
                    {navItems.map(renderNavItem)}
                </ul>
            </nav>
            <div className="border-t p-4">
                {isUser ? (
                    <Link
                        to="/profile"
                        className="block rounded-lg transition-colors hover:bg-muted"
                    >
                        {renderAvatar()}
                    </Link>
                ) : renderAvatar()}
                <Button
                    variant="text"
                    onClick={handleLogout}
                    startIcon={<Logout sx={{fontSize: 16}}/>}
                    sx={{
                        mt: 1,
                        width: "100%",
                        justifyContent: "flex-start",
                        gap: 1,
                        color: "var(--muted-foreground)",
                        textTransform: "none",
                        fontSize: "0.875rem",
                        fontWeight: 500,
                        padding: "6px 12px",
                        borderRadius: "8px",
                        "&:hover": {
                            color: "var(--destructive)",
                            backgroundColor: "var(--muted)",
                        },
                    }}
                >
                    Abmelden
                </Button>
            </div>
        </div>
    )
}
