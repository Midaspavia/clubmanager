import {Outlet, useLocation} from "react-router-dom"
import Mail from "@mui/icons-material/Mail"
import Menu from "@mui/icons-material/Menu"
import People from "@mui/icons-material/People"
import Layers from "@mui/icons-material/Layers"
import CalendarMonth from "@mui/icons-material/CalendarMonth"
import Settings from "@mui/icons-material/Settings"
import Terminal from "@mui/icons-material/Terminal"
import {Button, Drawer} from "@mui/material"
import {useState} from "react"
import {NavContent} from "@/components/NavContent"
import {useUserContext} from "@/context/UserContext"
import {ROUTES} from "@/data/routes.ts";

/**
 * Main dashboard layout with sidebar navigation and header.
 * Mobile view includes a sheet-based menu.
 * The layout uses React Router's Outlet to render nested routes.
 */
export default function DashboardLayout() {
    const location = useLocation()
    const [mobileOpen, setMobileOpen] = useState(false)
    const {isAdmin, isTrainer, isUser} = useUserContext()

    // Navigation items for admin and trainer roles
    const adminTrainerItems = [
        {icon: People, label: "Mitglieder", href: ROUTES.MEMBERS},
        {icon: Layers, label: "Gruppen", href: ROUTES.GROUPS},
        {icon: Mail, label: "E-Mail", href: ROUTES.EMAIL},
    ]
    // Navigation items for admin role
    const adminItems = [
        {icon: Settings, label: "Einstellungen", href: ROUTES.SETTINGS},
        {icon: Terminal, label: "Logs", href: ROUTES.LOGS},
    ]
    // Navigation items for regular users
    const userItems = [
        {icon: CalendarMonth, label: "Events", href: ROUTES.EVENTS},
    ]

    // Navigation items for the sidebar and mobile menu. Each item includes an icon, label, and href.
    const navItems = [
        ...((isAdmin || isTrainer) ? adminTrainerItems : []),
        ...((isUser) ? userItems : []),
        ...(isAdmin ? adminItems : []),
    ]

    return (
        <div className="flex h-screen bg-muted/20">
            {/* Sidebar - Desktop */}
            <aside className="hidden w-48 flex-col border-r bg-card md:flex">
                <NavContent navItems={navItems} currentPath={location.pathname}/>
            </aside>

            {/* Mobile Drawer */}
            <Drawer
                anchor="left"
                open={mobileOpen}
                onClose={() => setMobileOpen(false)}
            >
                <div style={{ width: 256, paddingTop: 16 }}>
                    <NavContent navItems={navItems} currentPath={location.pathname}/>
                </div>
            </Drawer>

            {/* Main Content */}
            <div className="flex flex-1 flex-col overflow-hidden">
                {/* Header */}
                <header className="flex h-16 items-center justify-between border-b bg-card px-6 md:hidden">
                    <div className="flex items-center gap-4 md:hidden">
                        <Button
                            variant="text"
                            sx={{
                                minWidth: 0,
                                p: 0,
                                "& .MuiButton-startIcon": {
                                    m: 0,
                                },
                            }}
                            startIcon={<Menu sx={{fontSize: 5}}/>}
                            onClick={() => setMobileOpen(true)}
                        />
                        <span className="font-bold">Vereinsportal</span>
                    </div>

                    <div className="hidden flex-1 items-center gap-4 md:flex md:max-w-md">
                        <div className="relative w-full">
                        </div>
                    </div>

                    <div className="flex items-center gap-4">
                    </div>
                </header>

                {/* Page Content */}
                <main className="flex-1 overflow-y-auto p-6">
                    <Outlet/>
                </main>
            </div>
        </div>
    )
}
