import type {ReactNode} from "react"
import {Button, Dialog, DialogActions, DialogContent, DialogContentText, DialogTitle, Typography} from "@mui/material"
import {colors} from "@/theme"

export function HighlightedText({children, color}: {children: ReactNode; color?: string}) {
	return (
		<Typography component="span" sx={{fontWeight: "bold", color: color ?? colors.destructive}}>
			{children}
		</Typography>
	)
}

interface ConfirmDialogProps {
	open: boolean
	title: string
	text: ReactNode
	confirmLabel?: string
	confirmColor?: "primary" | "error"
	errorMessage?: string | null
	isPending?: boolean
	onClose: () => void
	onConfirm: () => void
}

export function ConfirmDialog({
	open,
	title,
	text,
	confirmLabel = "Bestätigen",
	confirmColor = "primary",
	errorMessage,
	isPending = false,
	onClose,
	onConfirm,
}: ConfirmDialogProps) {
	return (
		<Dialog open={open} onClose={onClose}>
			<DialogTitle>{title}</DialogTitle>
			<DialogContent>
				<DialogContentText>{text}</DialogContentText>
				{errorMessage && (
					<Typography variant="body2" color="error" sx={{mt: 2}} role="alert">
						{errorMessage}
					</Typography>
				)}
			</DialogContent>
			<DialogActions>
				<Button onClick={onClose} disabled={isPending}>
					Abbrechen
				</Button>
				<Button onClick={onConfirm} loading={isPending} color={confirmColor} variant="contained">
					{confirmLabel}
				</Button>
			</DialogActions>
		</Dialog>
	)
}
