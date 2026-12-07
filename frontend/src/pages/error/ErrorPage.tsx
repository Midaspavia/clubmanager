import {Box, Button, Container, Typography} from "@mui/material";
import type {SvgIconComponent} from "@mui/icons-material";
import type {ReactNode} from "react";

type ErrorPageButton = {
    label: string;
    icon?: SvgIconComponent;
    variant?: "contained" | "outlined";
    onClick: () => void;
};

type ErrorPageProps = {
    code?: string;
    title: string;
    description?: ReactNode;
    icon?: ReactNode;
    buttons?: ErrorPageButton[];
    fullPage?: boolean;
};

export default function ErrorPage({
    code,
    title,
    description,
    icon,
    buttons = [],
    fullPage = false,
}: Readonly<ErrorPageProps>) {
    const minHeight = fullPage ? "100vh" : "60vh";

    return (
        <Box
            sx={{
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                backgroundColor: fullPage ? "background.default" : undefined,
                minHeight,
            }}
        >
            <Container maxWidth="sm">
                <Box
                    sx={{
                        textAlign: "center",
                        display: "flex",
                        flexDirection: "column",
                        alignItems: "center",
                        gap: 3,
                    }}
                >
                    {code && (
                        <Box
                            sx={{
                                fontSize: {xs: "80px", sm: "120px"},
                                fontWeight: "bold",
                                color: "primary.main",
                                opacity: 0.8,
                                lineHeight: 1,
                            }}
                        >
                            {code}
                        </Box>
                    )}

                    {icon && !code && (
                        <Box sx={{display: "flex", justifyContent: "center"}}>
                            {icon}
                        </Box>
                    )}

                    <Typography
                        variant={fullPage ? "h4" : "h5"}
                        component="h1"
                        sx={{fontWeight: 600, color: "text.primary"}}
                    >
                        {title}
                    </Typography>

                    {description && (
                        <Typography
                            variant="body1"
                            sx={{color: "text.secondary", lineHeight: 1.6, maxWidth: 400}}
                        >
                            {description}
                        </Typography>
                    )}

                    {buttons.length > 0 && (
                        <Box
                            sx={{
                                display: "flex",
                                gap: 2,
                                justifyContent: "center",
                                pt: 1,
                                flexWrap: "wrap",
                            }}
                        >
                            {buttons.map((btn) => (
                                <Button
                                    key={btn.label}
                                    variant={btn.variant ?? "contained"}
                                    startIcon={btn.icon ? <btn.icon /> : undefined}
                                    onClick={btn.onClick}
                                >
                                    {btn.label}
                                </Button>
                            ))}
                        </Box>
                    )}
                </Box>
            </Container>
        </Box>
    );
}
