import {useState} from "react"
import {Alert, Box, Button, Card, CardContent, Divider, IconButton, InputAdornment, TextField} from "@mui/material"
import type {TextFieldProps} from "@mui/material"
import AlternateEmail from "@mui/icons-material/AlternateEmail"
import LockReset from "@mui/icons-material/LockReset"
import Visibility from "@mui/icons-material/Visibility"
import VisibilityOff from "@mui/icons-material/VisibilityOff"
import {SectionHeader} from "@/components/SectionHeader"
import {PageHeader} from "@/components/PageHeader"
import {ConfirmDialog} from "@/components/ConfirmDialog"
import {useUserContext} from "@/context/UserContext"
import {useChangePasswordOldPassword, useRequestEmailChange} from "@/api/generated/mitgliederverwaltung"
import {getErrorMessage} from "@/utils/errorHandler.ts";
import ZSnackbar from "@/components/ZSnackbar.tsx";

const MIN_PASSWORD_LENGTH = 10

function PasswordField(props: Omit<TextFieldProps, "type">) {
	const [show, setShow] = useState(false)
	return (
		<TextField
			{...props}
			fullWidth
			required
			type={show ? "text" : "password"}
			slotProps={{input: {endAdornment: (
				<InputAdornment position="end">
					<IconButton onClick={() => setShow((v) => !v)} edge="end">
						{show ? <VisibilityOff /> : <Visibility />}
					</IconButton>
				</InputAdornment>
			)}}}
		/>
	)
}

export default function Profile() {
	const {currentUser} = useUserContext()
	const {mutateAsync: changePassword, isPending} = useChangePasswordOldPassword()
	const {mutateAsync: requestEmailChange, isPending: isEmailPending} = useRequestEmailChange()

	const [oldPassword, setOldPassword] = useState("")
	const [newPassword, setNewPassword] = useState("")
	const [confirmPassword, setConfirmPassword] = useState("")
	const [errorMessage, setErrorMessage] = useState<string | null>(null)
	const [successMessage, setSuccessMessage] = useState<string | null>(null)

	const [newEmail, setNewEmail] = useState("")
	const [emailError, setEmailError] = useState<string | null>(null)
	const [emailDialogOpen, setEmailDialogOpen] = useState(false)

	const handleEmailChangeConfirm = async () => {
		const userId = currentUser?.["userId"] as string | undefined
		if (!userId) {
			setEmailError("Benutzer-ID nicht verfügbar. Bitte neu einloggen.")
			setEmailDialogOpen(false)
			return
		}
		try {
			await requestEmailChange({id: userId, data: {newEmail}})
			setSuccessMessage(`Eine Bestätigungs-E-Mail wurde an ${newEmail} gesendet.`)
			setNewEmail("")
		} catch (error) {
			setEmailError(getErrorMessage(error))
		} finally {
			setEmailDialogOpen(false)
		}
	}

	const handleSubmit = async (event: { preventDefault(): void }) => {
		event.preventDefault()
		setErrorMessage(null)
		setSuccessMessage(null)

		if (newPassword.length < MIN_PASSWORD_LENGTH) {
			setErrorMessage(`Das Passwort muss mindestens ${MIN_PASSWORD_LENGTH} Zeichen lang sein.`)
			return
		}

		if (!/[A-Z]/.test(newPassword) || !/[a-z]/.test(newPassword) || !/\d/.test(newPassword) || !/[^A-Za-z0-9]/.test(newPassword)) {
			setErrorMessage("Das Passwort muss Gross- und Kleinbuchstaben, eine Zahl und ein Sonderzeichen enthalten.")
			return
		}

		if (newPassword !== confirmPassword) {
			setErrorMessage("Die Passwörter stimmen nicht überein.")
			return
		}

		const userId = currentUser?.["userId"] as string | undefined
		if (!userId) {
			setErrorMessage("Benutzer-ID nicht verfügbar. Bitte neu einloggen.")
			return
		}

		try {
			await changePassword({
				id: userId,
				data: {old_password: oldPassword, new_password: newPassword},
			})
			setSuccessMessage("Passwort wurde erfolgreich geändert.")
			setOldPassword("")
			setNewPassword("")
			setConfirmPassword("")
		} catch (error) {
			setErrorMessage(getErrorMessage(error))
		}
	}

	return (
		<Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
			<PageHeader
				title="Profil"
				description="Verwalten Sie Ihre persönlichen Kontoeinstellungen."
			/>

			<Card variant="outlined" sx={{overflow: "hidden"}}>
				<CardContent sx={{p: {xs: 2.5, md: 3.5}}}>
					<Box sx={{display: "flex", flexDirection: "column", gap: 3}}>
						<Box
							component="form"
							onSubmit={handleSubmit}
							sx={{display: "flex", flexDirection: "column", gap: 3}}
						>
							<SectionHeader
								icon={LockReset}
								title="Passwort ändern"
								description="Aktualisieren Sie hier Ihr Passwort."
							/>

							{errorMessage && <Alert severity="error">{errorMessage}</Alert>}

							<Box
								sx={{
									display: "grid",
									gap: 2,
									gridTemplateColumns: {xs: "1fr", md: "repeat(3, minmax(0, 1fr))"},
								}}
							>
								<PasswordField
									label="Aktuelles Passwort"
									value={oldPassword}
									onChange={(e) => setOldPassword(e.target.value)}
									autoComplete="current-password"
								/>
								<PasswordField
									label="Neues Passwort"
									value={newPassword}
									onChange={(e) => setNewPassword(e.target.value)}
									autoComplete="new-password"
								/>
								<PasswordField
									label="Neues Passwort bestätigen"
									value={confirmPassword}
									onChange={(e) => setConfirmPassword(e.target.value)}
									autoComplete="new-password"
								/>
								<Box sx={{gridColumn: {xs: "auto", md: "1 / -1"}}}>
									<Button type="submit" variant="contained" loading={isPending}>
										Passwort aktualisieren
									</Button>
								</Box>
							</Box>
						</Box>

						<Divider />

						<Box
							component="form"
							onSubmit={(e) => { e.preventDefault(); setEmailDialogOpen(true) }}
							sx={{display: "flex", flexDirection: "column", gap: 3}}
						>
							<SectionHeader
								icon={AlternateEmail}
								title="E-Mail-Adresse ändern"
								description="Ändern Sie hier Ihre E-Mail-Adresse. Sie erhalten eine Bestätigungs-E-Mail."
							/>

							{emailError && <Alert severity="error">{emailError}</Alert>}

							<Box
								sx={{
									display: "grid",
									gap: 2,
									gridTemplateColumns: {xs: "1fr", md: "repeat(3, minmax(0, 1fr))"},
								}}
							>
								<TextField
									label="Neue E-Mail-Adresse"
									type="email"
									fullWidth
									required
									value={newEmail}
									onChange={(e) => setNewEmail(e.target.value)}
									autoComplete="email"
								/>
								<Box sx={{gridColumn: {xs: "auto", md: "1 / -1"}}}>
									<Button
										type="submit"
										variant="contained"
										loading={isEmailPending}
									>
										E-Mail-Adresse ändern
									</Button>
								</Box>
							</Box>
						</Box>
					</Box>
				</CardContent>
			</Card>

			<ConfirmDialog
				open={emailDialogOpen}
				title="E-Mail-Adresse ändern"
				text={`Möchten Sie Ihre E-Mail-Adresse wirklich zu "${newEmail}" ändern? Sie erhalten eine Bestätigungs-E-Mail an die neue Adresse.`}
				isPending={isEmailPending}
				onClose={() => setEmailDialogOpen(false)}
				onConfirm={handleEmailChangeConfirm}
			/>

            <ZSnackbar
                open={!!successMessage}
                message={successMessage}
                onClose={() => setSuccessMessage(null)}
            />
		</Box>
	)
}
