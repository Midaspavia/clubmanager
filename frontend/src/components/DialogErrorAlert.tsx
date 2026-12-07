import { Box, Typography } from "@mui/material";
import type { SxProps, Theme } from "@mui/material/styles";

export interface DialogErrorAlertProps {
    readonly title?: string;
    readonly message?: string | null;
    readonly errors?: string[] | null;
    readonly sx?: SxProps<Theme>;
}

export function DialogErrorAlert({ title, message, errors, sx }: DialogErrorAlertProps) {
    const resolvedErrors = (errors ?? []).filter((error): error is string => Boolean(error?.trim()));
    
    const resolvedMessage = message?.trim() ?? "";
    const hasErrors = resolvedErrors.length > 0;
    const hasMessage = resolvedMessage.length > 0;

    if (!hasErrors && !hasMessage) {
        return null;
    }

    return (
        <Box
            role="alert"
            sx={{
                p: 2,
                backgroundColor: "#fee",
                color: "#c00",
                border: "1px solid #fcc",
                borderRadius: 1,
                ...sx,
            }}
        >
            {title && (
                <Typography variant="subtitle2" sx={{ fontWeight: 600, mb: 1 }}>
                    {title}
                </Typography>
            )}
            {hasErrors ? (
                resolvedErrors.map((error) => (
                    <Typography key={error} variant="body2">
                        • {error}
                    </Typography>
                ))
            ) : (
                <Typography variant="body2">{resolvedMessage}</Typography>
            )}
        </Box>
    );
}
