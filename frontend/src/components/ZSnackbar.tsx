import {Alert, type AlertProps, Snackbar} from "@mui/material";

interface ZSnackbarProps {
    open: boolean;
    message: string | null;
    onClose: () => void;
    autoHideDuration?: number | null;
    severity?: AlertProps['severity'];  // 'success' | 'error' | 'warning' | 'info'
}

/**
 * A reusable Snackbar component that displays messages with different severity levels.
 *
 * @param {boolean} open - Whether the Snackbar is open or not.
 * @param {string | null} message - The message to display in the Snackbar.
 * @param {() => void} onClose - Function to call when the Snackbar is closed.
 * @param {number | null} [autoHideDuration=5000] - Duration in milliseconds before the Snackbar auto-hides. Set to null to disable auto-hide.
 * @param {'success' | 'error' | 'warning' | 'info'} [severity='success'] - The severity level of the message, which determines the color of the Alert.
 * @returns A Snackbar component with an Alert inside it, displaying the provided message and severity.
 */
export default function ZSnackbar(
    {
        open,
        message,
        onClose,
        autoHideDuration = 5000,
        severity = 'success'
    }: ZSnackbarProps) {
    return (
        <Snackbar
            open={open}
            autoHideDuration={autoHideDuration}
            onClose={onClose}
            anchorOrigin={{vertical: 'top', horizontal: 'right'}}
        >
            <Alert onClose={onClose} severity={severity} sx={{width: '100%'}}>
                {message}
            </Alert>
        </Snackbar>
    );
}
