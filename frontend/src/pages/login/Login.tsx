import {type SubmitEvent, useState, useEffect} from "react"
import {useNavigate, useSearchParams} from "react-router-dom"
import {
    Alert,
    Box,
    Button,
    Card,
    CardContent,
    Container,
    Dialog,
    DialogActions,
    DialogContent,
    DialogTitle,
    IconButton,
    InputAdornment,
    Stack,
    TextField,
    Typography,
} from "@mui/material"
import Visibility from "@mui/icons-material/Visibility"
import VisibilityOff from "@mui/icons-material/VisibilityOff"
import {getCurrentUser, setAuthTokens} from "@/api/axiosInstance"
import {useLogin, useResetPassword, useCheckFirstAdminExists} from "@/api/generated/mitgliederverwaltung";
import {getRoleLandingPath} from "@/utils/roleNavigation"
import {getErrorMessage} from "@/utils/errorHandler.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";
import {unwrapData} from "@/utils/unwrapData.ts";
import {ROUTES} from "@/data/routes.ts";

/** Renders the login page and handles the local demo authentication flow. */
export default function Login() {
    const navigate = useNavigate()
    const [searchParams] = useSearchParams()
    const clubName = import.meta.env.VITE_CLUB_NAME?.trim() || "Kein Clubname gesetzt"

    // Login form state
    const [email, setEmail] = useState("")
    const [password, setPassword] = useState("")
    const [showPassword, setShowPassword] = useState(false)
    const [errorMessage, setErrorMessage] = useState<string | null>(null)
    const [successMessage, setSuccessMessage] = useState<string | null>(null)

    // Forgot password dialog state
    const [isForgotDialogOpen, setIsForgotDialogOpen] = useState(false)
    const [resetEmail, setResetEmail] = useState("")

    const {mutateAsync: login, isPending: isLoading} = useLogin()
    const {mutateAsync: resetPassword} = useResetPassword()
    const {data: adminExists, isLoading: isCheckingAdmin} = useCheckFirstAdminExists()

    // Redirect to the registration page if no admin exists, otherwise stay on login
    useEffect(() => {
        const data = unwrapData<boolean>(adminExists) ?? true
        if (!isCheckingAdmin && !data) {
            navigate(ROUTES.REGISTER_FIRST_ADMIN)
        }
    }, [adminExists, isCheckingAdmin, navigate])

    /**
     * Handles login form submission against the backend auth endpoint.
     * @param event - The form submit event.
     */
    const handleSubmit = async (event: SubmitEvent<HTMLFormElement>) => {
        event.preventDefault()
        setErrorMessage(null)
        setSuccessMessage(null)

        try {
            const response = await login({
                data: {email: email.trim().toLowerCase(), password}
            })

            const tokenData = response as unknown as { accessToken?: string; refreshToken?: string }
            const {accessToken, refreshToken} = tokenData

            if (!accessToken || !refreshToken) {
                setErrorMessage("Anmeldung fehlgeschlagen. Ungueltige Serverantwort.")
                return
            }

            setAuthTokens({accessToken, refreshToken})
            const redirectPath = searchParams.get("redirect")
            const targetPath = redirectPath || getRoleLandingPath(getCurrentUser()?.role)
            navigate(targetPath, {replace: true})

        } catch (error) {
            setErrorMessage(getErrorMessage(error))
        }
    }

    /**
     * Handles forgot-password form submission and prepares the reset link target.
     * @param event - The form submit event.
     */
    const handleForgotPasswordSubmit = async (event: SubmitEvent<HTMLFormElement>) => {
        event.preventDefault()

        const normalizedResetEmail = resetEmail.trim().toLowerCase()
        try {
            await resetPassword({data: {email: normalizedResetEmail}})
            setSuccessMessage("Falls die E-Mail-Adresse registriert ist, wurde ein Link zum Zurücksetzen gesendet.")
            closeForgotDialog()
        } catch (error) {
            setErrorMessage(getErrorMessage(error))
            closeForgotDialog()
        }
    }

    /** Opens the forgot-password dialog and resets its local state. */
    const openForgotDialog = () => {
        setResetEmail("")
        setSuccessMessage(null)
        setErrorMessage(null)
        setIsForgotDialogOpen(true)
    }

    /** Closes the forgot-password dialog. */
    const closeForgotDialog = () => {
        setIsForgotDialogOpen(false)
    }

    return (
        <Box
            sx={{
                minHeight: "100vh",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                bgcolor: "background.default",
                px: 2,
                py: 4,
            }}
        >
            <Container maxWidth="sm" disableGutters>
                <Stack spacing={1.5} sx={{mb: 3, textAlign: "center"}}>
                    <Typography variant="h4" component="h1" fontWeight={700}>
                        {clubName}
                    </Typography>
                </Stack>

                <Card elevation={2} sx={{borderRadius: 3}}>
                    <CardContent sx={{p: {xs: 3, sm: 4}}}>
                        <Box component="form" onSubmit={handleSubmit} noValidate>
                            <Stack spacing={3}>
                                <Box sx={{mb: 2}}>
                                    <Typography variant="h4" component="h2" fontWeight={700} gutterBottom>
                                        Anmelden
                                    </Typography>
                                    <Typography variant="body2" color="text.secondary">
                                        Falls du noch
                                        keinen Zugang hast, wende dich an deinen Administrator.
                                    </Typography>
                                </Box>

                                {errorMessage && (
                                    <Alert severity="error" onClose={() => setErrorMessage(null)}>
                                        {errorMessage}
                                    </Alert>
                                )}

                                <Stack spacing={0.5}>
                                    <TextField
                                        label="E-Mail"
                                        type="text"
                                        required
                                        sx={{mb: 0.5}}
                                        value={email}
                                        onChange={(event) => {
                                            setEmail(event.target.value)
                                            if (errorMessage) {
                                                setErrorMessage(null)
                                            }
                                        }}
                                        helperText=" "
                                        fullWidth
                                        autoComplete="email"
                                        slotProps={{htmlInput: {inputMode: "email"}}}
                                    />

                                    <TextField
                                        label="Passwort"
                                        type={showPassword ? "text" : "password"}
                                        value={password}
                                        onChange={(event) => {
                                            setPassword(event.target.value)
                                            if (errorMessage) {
                                                setErrorMessage(null)
                                            }
                                        }}
                                        fullWidth
                                        autoComplete="current-password"
                                        slotProps={{
                                            input: {
                                                endAdornment: (
                                                    <InputAdornment position="end">
                                                        <IconButton
                                                            onClick={() => setShowPassword((prev) => !prev)}
                                                            edge="end"
                                                            aria-label={showPassword ? "Passwort verbergen" : "Passwort anzeigen"}
                                                        >
                                                            {showPassword ? <VisibilityOff/> : <Visibility/>}
                                                        </IconButton>
                                                    </InputAdornment>
                                                ),
                                            },
                                        }}
                                    />

                                    <Button
                                        type="button"
                                        variant="text"
                                        size="small"
                                        onClick={openForgotDialog}
                                        sx={{alignSelf: "flex-start", px: 0, textTransform: "none"}}
                                    >
                                        Passwort vergessen?
                                    </Button>

                                    <Button
                                        type="submit"
                                        variant="contained"
                                        size="large"
                                        fullWidth
                                        loading={isLoading}
                                        disabled={isLoading}
                                    >
                                        Login
                                    </Button>
                                </Stack>
                            </Stack>

                            <ZSnackbar
                                open={!!successMessage}
                                message={successMessage}
                                onClose={() => setSuccessMessage(null)}
                            />

                        </Box>
                    </CardContent>
                </Card>

                <Dialog open={isForgotDialogOpen} onClose={closeForgotDialog} fullWidth maxWidth="sm">
                    <DialogTitle>Passwort vergessen</DialogTitle>
                    <DialogContent>
                        <Box component="form" onSubmit={handleForgotPasswordSubmit}>
                            <Stack spacing={2} sx={{pt: 1}}>
                                <Typography variant="body2" color="text.secondary">
                                    Bitte gib deine E-Mail-Adresse ein, um einen Reset-Link zu erstellen.
                                </Typography>

                                <TextField
                                    label="E-Mail"
                                    type="email"
                                    required
                                    value={resetEmail}
                                    onChange={(event) => {
                                        setResetEmail(event.target.value)
                                    }}
                                    helperText=" "
                                    fullWidth
                                    autoComplete="email"
                                    slotProps={{htmlInput: {inputMode: "email"}}}
                                />

                                <DialogActions sx={{px: 0, pb: 0}}>
                                    <Button type="button" onClick={closeForgotDialog}>
                                        Schliessen
                                    </Button>
                                    <Button type="submit" variant="contained">
                                        Link erstellen
                                    </Button>
                                </DialogActions>
                            </Stack>
                        </Box>
                    </DialogContent>
                </Dialog>
            </Container>
        </Box>
    )
}
