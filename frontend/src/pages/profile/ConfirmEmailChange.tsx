import {useEffect, useRef, useState} from "react"
import {useSearchParams, useNavigate} from "react-router-dom"
import {Alert, Box, Button, Card, CardContent, CircularProgress, Typography} from "@mui/material"
import CheckCircleOutline from "@mui/icons-material/CheckCircleOutline"
import ErrorOutline from "@mui/icons-material/ErrorOutline"
import {PageHeader} from "@/components/PageHeader"
import {useConfirmEmailChange} from "@/api/generated/mitgliederverwaltung"
import {getErrorMessage} from "@/utils/errorHandler"
import {ROUTES} from "@/data/routes.ts";

type Status = "pending" | "success" | "error"

export default function ConfirmEmailChange() {
    const [searchParams] = useSearchParams()
    const navigate = useNavigate()
    const token = searchParams.get("token")

    const [status, setStatus] = useState<Status>("pending")
    const [errorMessage, setErrorMessage] = useState<string | null>(null)

    const {mutateAsync: confirmEmailChange} = useConfirmEmailChange()
    const hasCalledRef = useRef(false)

    useEffect(() => {
        if (hasCalledRef.current) {
            return
        }
        hasCalledRef.current = true

        if (!token) {
            setErrorMessage("Kein Token gefunden. Bitte verwenden Sie den Link aus der Bestätigungs-E-Mail.")
            setStatus("error")
            return
        }

        confirmEmailChange({data: {email_change_token: token}})
            .then(() => {
                setStatus("success")
            })
            .catch((error) => {
                setErrorMessage(getErrorMessage(error))
                setStatus("error")
            })
    }, [confirmEmailChange, token])

    return (
        <Box sx={{display: "flex", flexDirection: "column", gap: 3, maxWidth: 520, mx: "auto", mt: {xs: 4, md: 8}, px: 2}}>
            <PageHeader
                title="E-Mail-Adresse bestätigen"
                description="Bestätigung Ihrer neuen E-Mail-Adresse."
            />

            <Card variant="outlined">
                <CardContent sx={{p: {xs: 2.5, md: 3.5}}}>
                    {status === "pending" && (
                        <Box sx={{display: "flex", flexDirection: "column", alignItems: "center", gap: 2, py: 2}}>
                            <CircularProgress />
                            <Typography color="text.secondary">
                                Ihre E-Mail-Adresse wird bestätigt…
                            </Typography>
                        </Box>
                    )}

                    {status === "success" && (
                        <Box sx={{display: "flex", flexDirection: "column", alignItems: "center", gap: 2, py: 2}}>
                            <CheckCircleOutline color="success" sx={{fontSize: 48}} />
                            <Alert severity="success" sx={{width: "100%"}}>
                                Ihre E-Mail-Adresse wurde erfolgreich geändert. Sie können sich ab sofort mit der neuen Adresse einloggen.
                            </Alert>
                            <Button variant="contained" onClick={() => navigate(ROUTES.LOGIN)}>
                                Zum Login
                            </Button>
                        </Box>
                    )}

                    {status === "error" && (
                        <Box sx={{display: "flex", flexDirection: "column", alignItems: "center", gap: 2, py: 2}}>
                            <ErrorOutline color="error" sx={{fontSize: 48}} />
                            <Alert severity="error" sx={{width: "100%"}}>
                                {errorMessage ?? "Ein unbekannter Fehler ist aufgetreten."}
                            </Alert>
                            <Button variant="outlined" onClick={() => navigate(ROUTES.LOGIN)}>
                                Zum Login
                            </Button>
                        </Box>
                    )}
                </CardContent>
            </Card>
        </Box>
    )
}
