import { type SubmitEvent, useState } from "react"
import { Link as RouterLink, useNavigate, useSearchParams } from "react-router-dom"
import {
    Alert,
    Box,
    Button,
    Card,
    CardContent,
    Container, IconButton, InputAdornment,
    Link,
    Stack,
    TextField,
    Typography,
} from "@mui/material"
import {useChangePasswordResetToken} from "@/api/generated/mitgliederverwaltung";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";
import {isPasswordSecure} from "@/utils/passwordUtils.ts";
import {Visibility, VisibilityOff} from "@mui/icons-material";
import {ROUTES} from "@/data/routes.ts";

/** Renders the password reset page and validates local demo input. */
export default function ResetPassword() {
    const navigate = useNavigate()
    const {mutateAsync: changePasswordWithResetToken} = useChangePasswordResetToken()
    const [searchParams] = useSearchParams()
    const [newPassword, setNewPassword] = useState("")
    const [confirmPassword, setConfirmPassword] = useState("")
    const [showNewPassword, setShowNewPassword] = useState(false)
    const [showConfirmPassword, setShowConfirmPassword] = useState(false)
    const [errorMessage, setErrorMessage] = useState<string | null>(null)
    const [successMessage, setSuccessMessage] = useState<string | null>(null)


    /**
     * Validates the entered passwords and simulates a local reset success state.
     * @param event - The form submit event.
     */
    const handleSubmit = async (event: SubmitEvent<HTMLFormElement>) => {
        const REDIRECT_DELAY = 3000
        event.preventDefault()
        setErrorMessage(null)
        setSuccessMessage(null)

        const resultPasswordCheck = isPasswordSecure(newPassword, confirmPassword)
        if (resultPasswordCheck !== true) {
            setErrorMessage(resultPasswordCheck)
            return
        }

        const token = searchParams.get("token")
        if (!token) {
            setErrorMessage("Kein gültiger Reset-Token in der URL gefunden.")
            return
        }

        try {
            await changePasswordWithResetToken({
                data: {
                    password_reset_token: token,
                    new_password: newPassword
                }
            })

            setSuccessMessage("Passwort erfolgreich zurückgesetzt. Du wirst zum Login weitergeleitet...")
            setNewPassword("")
            setConfirmPassword("")

            setTimeout(() => {
                navigate(ROUTES.LOGIN)
            }, REDIRECT_DELAY)

        } catch (error) {
            setErrorMessage(getErrorMessage(error))
        }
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
                <Card elevation={2} sx={{ borderRadius: 3 }}>
                    <CardContent sx={{ p: { xs: 3, sm: 4 } }}>
                        <Stack spacing={3} component="form" onSubmit={handleSubmit} noValidate>
                            <Typography variant="h4" component="h1" fontWeight={700} gutterBottom>
                                Passwort zurücksetzen
                            </Typography>

                            {errorMessage && (
                                <Alert severity="error" onClose={() => setErrorMessage(null)}>
                                    {errorMessage}
                                </Alert>
                            )}

                            <TextField
                                label="Neues Passwort"
                                type={showNewPassword ? "text" : "password"}
                                value={newPassword}
                                onChange={(event) => setNewPassword(event.target.value)}
                                fullWidth
                                autoComplete="new-password"
                                slotProps={{
                                    input: {
                                        endAdornment: (
                                            <InputAdornment position="end">
                                                <IconButton
                                                    onClick={() => setShowNewPassword((prev) => !prev)}
                                                    edge="end"
                                                    aria-label={showNewPassword ? "Passwort verbergen" : "Passwort anzeigen"}
                                                >
                                                    {showNewPassword ? <VisibilityOff /> : <Visibility />}
                                                </IconButton>
                                            </InputAdornment>
                                        ),
                                    },
                                }}
                            />

                            <TextField
                                label="Neues Passwort bestätigen"
                                type={showConfirmPassword ? "text" : "password"}
                                value={confirmPassword}
                                onChange={(event) => setConfirmPassword(event.target.value)}
                                fullWidth
                                autoComplete="new-password"
                                slotProps={{
                                    input: {
                                        endAdornment: (
                                            <InputAdornment position="end">
                                                <IconButton
                                                    onClick={() => setShowConfirmPassword((prev) => !prev)}
                                                    edge="end"
                                                    aria-label={showConfirmPassword ? "Passwort verbergen" : "Passwort anzeigen"}
                                                >
                                                    {showConfirmPassword ? <VisibilityOff /> : <Visibility />}
                                                </IconButton>
                                            </InputAdornment>
                                        ),
                                    },
                                }}
                            />

                            <Button type="submit" variant="contained" size="large" fullWidth>
                                Passwort speichern
                            </Button>

                            <Link component={RouterLink} to={ROUTES.LOGIN} underline="hover" sx={{ textAlign: "center" }}>
                                Zurück zum Login
                            </Link>

                            <ZSnackbar
                                open={!!successMessage}
                                message={successMessage}
                                onClose={() => setSuccessMessage(null)}
                            />

                        </Stack>
                    </CardContent>
                </Card>
            </Container>
        </Box>
    )
}
