import {BrowserRouter as Router, Route, Routes} from "react-router-dom"
import {CssBaseline, ThemeProvider} from "@mui/material"
import {theme} from "./theme"
import DashboardLayout from "@/layouts/DashboardLayout"
import Members from "@/pages/members/Members"
import Groups from "@/pages/groups/Groups"
import Email from "@/pages/email/Email"
import Events from "@/pages/events/Events"
import AdminSettings from "@/pages/adminSettings/AdminSettings"
import Profile from "@/pages/profile/Profile"
import Login from "@/pages/login/Login.tsx"
import RegisterFirstAdmin from "@/pages/login/RegisterFirstAdmin.tsx"
import ResetPassword from "@/pages/login/ResetPassword.tsx"
import NotFound from "@/pages/error/NotFound"
import ProtectedRoute from "@/components/ProtectedRoute"
import RoleProtectedRoute from "@/components/RoleProtectedRoute"
import {clearAuthTokens, getAccessToken, isAccessTokenExpired} from "@/api/axiosInstance"
import {ROLE_ADMIN, ROLE_MEMBER, ROLE_TRAINER, UserProvider} from "@/context/UserContext"
import LogsPage from "./pages/logsPage/LogsPage.tsx";
import ConfirmEmailChange from "@/pages/profile/ConfirmEmailChange.tsx";
import {ROUTES} from "@/data/routes.ts";

/**
 * The main application component that sets up the theme and routing for the admin console.
 */
export default function App() {
    // Routes that are accessible to both admin and trainer roles
    const adminTrainerRoutes = [
        {path: "members", element: <Members />},
        {path: "groups/:groupId?", element: <Groups />},
        {path: "email", element: <Email />},
    ]
    // Admin-only routes
    const adminRoutes = [
        {path: "settings", element: <AdminSettings />},
        {path: "logs", element: <LogsPage />},
    ]
    // User-only routes
    const userRoutes = [
        {path: "events/:eventId?", element: <Events />},
        {path: "profile", element: <Profile />}
    ]

    const token = getAccessToken()
    const isAuthenticated = Boolean(token) && !isAccessTokenExpired(token ?? "")

    if (token && !isAuthenticated) {
        clearAuthTokens()
    }

    return (
        <ThemeProvider theme={theme}>
            <CssBaseline/>
            <UserProvider>
                <Router>
                    <Routes>
                        <Route path={ROUTES.LOGIN} element={<Login />} />
                        <Route path={ROUTES.REGISTER_FIRST_ADMIN} element={<RegisterFirstAdmin />} />
                        <Route path={ROUTES.RESET_PASSWORD} element={<ResetPassword />} />
                        <Route path={ROUTES.CHANGE_EMAIL} element={<ConfirmEmailChange />} />

                        <Route path="/" element={
                            <ProtectedRoute>
                                <DashboardLayout />
                            </ProtectedRoute>}>

                            {adminTrainerRoutes.map(({path, element}) => (
                                <Route
                                    key={path}
                                    path={path}
                                    element={
                                        <RoleProtectedRoute allowedRoles={[ROLE_ADMIN, ROLE_TRAINER]}>
                                            {element}
                                        </RoleProtectedRoute>
                                    }
                                />
                            ))}

                            {adminRoutes.map(({path, element}) => (
                                <Route
                                    key={path}
                                    path={path}
                                    element={
                                        <RoleProtectedRoute allowedRoles={[ROLE_ADMIN]}>
                                            {element}
                                        </RoleProtectedRoute>
                                    }
                                />
                            ))}

                            {userRoutes.map(({path, element}) => (
                                <Route
                                    key={path}
                                    path={path}
                                    element={
                                        <RoleProtectedRoute allowedRoles={[ROLE_MEMBER, ROLE_TRAINER, ROLE_ADMIN]}>
                                            {element}
                                        </RoleProtectedRoute>
                                    }
                                />
                            ))}
                        </Route>
                        <Route path="*" element={<NotFound />} />
                    </Routes>
                </Router>
            </UserProvider>
        </ThemeProvider>
    )
}
