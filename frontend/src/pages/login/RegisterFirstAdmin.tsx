import {useState, useEffect, type SubmitEvent} from "react"
import {useNavigate} from "react-router-dom"
import {
    Alert,
    Box,
    Button,
    Card,
    CardContent,
    Container,
    IconButton,
    InputAdornment,
    Stack,
    TextField,
    Typography,
} from "@mui/material"
import {Visibility, VisibilityOff} from "@mui/icons-material"
import {useCreateFirstAdmin, useCheckFirstAdminExists} from "@/api/generated/mitgliederverwaltung"
import {getErrorMessage} from "@/utils/errorHandler.ts"
import {isPasswordSecure} from "@/utils/passwordUtils.ts";
import {ROUTES} from "@/data/routes.ts";

const NAVIGATION_DELAY = 3000;
export default function RegisterFirstAdmin() {
    const navigate = useNavigate()
    const clubName = import.meta.env.VITE_CLUB_NAME?.trim() || "Kein Clubname gesetzt"

    const [firstName, setFirstName] = useState("")
    const [lastName, setLastName] = useState("")
    const [email, setEmail] = useState("")
    const [password, setPassword] = useState("")
    const [confirmPassword, setConfirmPassword] = useState("")
    const [showPassword, setShowPassword] = useState(false)
    const [errorMessage, setErrorMessage] = useState<string | null>(null)
    const [successMessage, setSuccessMessage] = useState<string | null>(null)

    const {data: adminExists, isLoading: isChecking} = useCheckFirstAdminExists()
    const {mutateAsync: createAdmin, isPending: isCreating} = useCreateFirstAdmin()

    useEffect(() => {
        if (!isChecking && adminExists) {
            navigate(ROUTES.LOGIN)
        }
    }, [adminExists, isChecking, navigate])

    const handleSubmit = async (event: SubmitEvent<HTMLFormElement>) => {
        event.preventDefault()
        setErrorMessage(null)

        const resultPasswordCheck = isPasswordSecure(password, confirmPassword)
        if (resultPasswordCheck !== true) {
            setErrorMessage(resultPasswordCheck)
            return
        }

        try {
            await createAdmin({
                data: {
                    member: {
                        firstName: firstName.trim(),
                        lastName: lastName.trim(),
                        email: email.trim().toLowerCase(),
                    },
                    password
                }
            })
            setSuccessMessage("Administrator erfolgreich erstellt. Du kannst dich jetzt anmelden.")
            setTimeout(() => navigate(ROUTES.LOGIN, {state: {message: "Administrator erfolgreich erstellt. Du kannst dich jetzt anmelden."}}), NAVIGATION_DELAY)
        } catch (error) {
            setErrorMessage(getErrorMessage(error))
        }
    }

    if (isChecking) {
        return null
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
                                        Ersten Admin registrieren
                                    </Typography>
                                    <Typography variant="body2" color="text.secondary">
                                        Es wurde noch kein Administrator-Konto gefunden. Bitte erstelle das erste Konto.
                                    </Typography>
                                </Box>

                                {errorMessage && (
                                    <Alert severity="error" variant="filled" onClose={() => setErrorMessage(null)}>
                                        {errorMessage}
                                    </Alert>
                                )}

                                {successMessage && (
                                    <Alert severity="success" variant="filled" onClose={() => setSuccessMessage(null)}>
                                        {successMessage}
                                    </Alert>
                                )}

                                <Stack spacing={2}>
                                    <TextField
                                        label="Vorname"
                                        required
                                        fullWidth
                                        value={firstName}
                                        onChange={(e) => setFirstName(e.target.value)}
                                    />
                                    <TextField
                                        label="Nachname"
                                        required
                                        fullWidth
                                        value={lastName}
                                        onChange={(e) => setLastName(e.target.value)}
                                    />
                                    <TextField
                                        label="E-Mail"
                                        type="email"
                                        required
                                        fullWidth
                                        value={email}
                                        onChange={(e) => setEmail(e.target.value)}
                                    />
                                    <TextField
                                        label="Passwort"
                                        type={showPassword ? "text" : "password"}
                                        required
                                        fullWidth
                                        value={password}
                                        onChange={(e) => setPassword(e.target.value)}
                                        slotProps={{
                                            input: {
                                                endAdornment: (
                                                    <InputAdornment position="end">
                                                        <IconButton
                                                            onClick={() => setShowPassword((prev) => !prev)}
                                                            edge="end"
                                                        >
                                                            {showPassword ? <VisibilityOff/> : <Visibility/>}
                                                        </IconButton>
                                                    </InputAdornment>
                                                ),
                                            },
                                        }}
                                    />
                                    <TextField
                                        label="Passwort bestätigen"
                                        type={showPassword ? "text" : "password"}
                                        required
                                        fullWidth
                                        value={confirmPassword}
                                        onChange={(e) => setConfirmPassword(e.target.value)}
                                    />

                                    <Button
                                        type="submit"
                                        variant="contained"
                                        size="large"
                                        fullWidth
                                        loading={isCreating}
                                        disabled={isCreating}
                                        sx={{mt: 2}}
                                    >
                                        Registrieren
                                    </Button>
                                </Stack>
                            </Stack>
                        </Box>
                    </CardContent>
                </Card>
            </Container>
        </Box>
    )
}
