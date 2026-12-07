import { createTheme, type PaletteMode } from "@mui/material/styles"

type ThemeTokens = {
    background: string
    foreground: string
    card: string
    cardForeground: string
    cardBackground: string
    primary: string
    primaryForeground: string
    secondary: string
    secondaryForeground: string
    muted: string
    mutedForeground: string
    warning: string
    warningForeground: string
    destructive: string
    destructiveForeground: string
    border: string
    input: string
    ring: string
    sidebar: string
    sidebarForeground: string
    sidebarPrimary: string
    sidebarPrimaryForeground: string
    sidebarAccent: string
    sidebarBorder: string
    organizerHighlight: string
    organizerIcon: string
}

declare module "@mui/material/styles" {
    interface Theme {
        customColors: ThemeTokens
    }

    interface ThemeOptions {
        customColors?: ThemeTokens
    }
}

const lightColors: ThemeTokens = {
    background: "#FFFFFF",
    foreground: "#1A1A2E",
    card: "#FFFFFF",
    cardForeground: "#1A1A2E",
    cardBackground: "#F8F8F8",
    primary: "#2E2E4D",
    primaryForeground: "#FAFAFF",
    secondary: "#F7F7FF",
    secondaryForeground: "#2E2E4D",
    muted: "#F7F7FF",
    mutedForeground: "#7A7A9D",
    warning: "#B7791F",
    warningForeground: "#FAFAFF",
    destructive: "#CF5844",
    destructiveForeground: "hsl(210 40% 98%)",
    border: "#EDEDF5",
    input: "#EDEDF5",
    ring: "#B4B4D1",
    sidebar: "#FAFAFF",
    sidebarForeground: "#1A1A2E",
    sidebarPrimary: "#2E2E4D",
    sidebarPrimaryForeground: "#FAFAFF",
    sidebarAccent: "#F7F7FF",
    sidebarBorder: "#EDEDF5",
    organizerHighlight: "#FFF8E1",
    organizerIcon: "#F9A825",
}

const darkColors: ThemeTokens = {
    background: "#1A1A2E",
    foreground: "#FAFAFF",
    card: "#2E2E4D",
    cardForeground: "#FAFAFF",
    cardBackground: "#2E2E4D",
    primary: "#EDEDF5",
    primaryForeground: "#2E2E4D",
    secondary: "#3A3A5C",
    secondaryForeground: "#FAFAFF",
    muted: "#3A3A5C",
    mutedForeground: "#B4B4D1",
    warning: "#D4A574",
    warningForeground: "#1A1A2E",
    destructive: "#E86B56",
    destructiveForeground: "hsl(210 40% 98%)",
    border: "#FFFFFF1A",
    input: "#FFFFFF26",
    ring: "#7D7DA3",
    sidebar: "#2E2E4D",
    sidebarForeground: "#FAFAFF",
    sidebarPrimary: "#5C5CAD",
    sidebarPrimaryForeground: "#FAFAFF",
    sidebarAccent: "#3A3A5C",
    sidebarBorder: "#FFFFFF1A",
    organizerHighlight: "#2D2200",
    organizerIcon: "#FFB300",
}

const themeTokensByMode: Record<PaletteMode, ThemeTokens> = {
    light: lightColors,
    dark: darkColors,
}

export const createAppTheme = (mode: PaletteMode = "light") => {
    const tokens = themeTokensByMode[mode]

    return createTheme({
        palette: {
            mode,
            background: {
                default: tokens.background,
                paper: tokens.card,
            },
            primary: {
                main: tokens.primary,
                contrastText: tokens.primaryForeground,
            },
            secondary: {
                main: tokens.secondary,
                contrastText: tokens.secondaryForeground,
            },
            warning: {
                main: tokens.warning,
                contrastText: tokens.warningForeground,
            },
            error: {
                main: tokens.destructive,
                contrastText: tokens.destructiveForeground,
            },
            text: {
                primary: tokens.foreground,
                secondary: tokens.mutedForeground,
            },
            divider: tokens.border,
        },
        customColors: tokens,
        shape: {
            borderRadius: 10, // 0.625rem from index.css
        },
        typography: {
            fontFamily: [
                "-apple-system",
                "BlinkMacSystemFont",
                '"Segoe UI"',
                "Roboto",
                "sans-serif",
            ].join(","),
        },
        components: {
            MuiCssBaseline: {
                styleOverrides: {
                    body: {
                        backgroundColor: tokens.background,
                        color: tokens.foreground,
                    },
                },
            },
            MuiButton: {
                styleOverrides: {
                    root: {
                        textTransform: "none",
                        fontWeight: 500,
                    },
                },
            },
            MuiOutlinedInput: {
                styleOverrides: {
                    notchedOutline: {
                        borderColor: tokens.input,
                    },
                },
            },
            MuiPaper: {
                styleOverrides: {
                    root: {
                        backgroundImage: "none",
                        backgroundColor: tokens.card,
                        color: tokens.cardForeground,
                    },
                },
            },
            MuiDrawer: {
                styleOverrides: {
                    paper: {
                        backgroundColor: tokens.sidebar,
                        color: tokens.sidebarForeground,
                        borderRight: `1px solid ${tokens.sidebarBorder}`,
                    },
                },
            },
            MuiAppBar: {
                styleOverrides: {
                    root: {
                        backgroundColor: tokens.card,
                        color: tokens.foreground,
                        borderBottom: `1px solid ${tokens.border}`,
                        boxShadow: "none",
                    },
                },
            },
            MuiListItemButton: {
                styleOverrides: {
                    root: {
                        borderRadius: 10,
                        "&.Mui-selected": {
                            backgroundColor: tokens.sidebarPrimary,
                            color: tokens.sidebarPrimaryForeground,
                            "&:hover": {
                                backgroundColor: tokens.sidebarPrimary,
                                opacity: 0.9,
                            },
                            "& .MuiListItemIcon-root": {
                                color: tokens.sidebarPrimaryForeground,
                            },
                        },
                        "&:hover": {
                            backgroundColor: tokens.sidebarAccent,
                        },
                    },
                },
            },
        },
    })
}

export const theme = createAppTheme("light")

export const colors = lightColors
export { lightColors, darkColors }
