import { SEARCH_DEBOUNCE_DELAY, useDebouncedSearch } from "@/hooks/useDebouncedSearch";
import { Autocomplete, Box, TextField } from "@mui/material";
import type { AutocompleteRenderInputParams } from "@mui/material/Autocomplete";
import type { SxProps, Theme } from "@mui/material/styles";
import type { ReactNode } from "react";

/**
 * Configuration for TextField variant
 */
export interface SearchTextFieldConfig {
    variant?: "text";
    label?: string;
    placeholder?: string;
    fullWidth?: boolean;
    size?: "small" | "medium";
    error?: boolean;
    helperText?: string;
    startAdornment?: ReactNode;
    sx?: SxProps<Theme>;
}

/**
 * Configuration for AutoComplete variant
 */
export interface SearchAutocompleteConfig<T> {
    variant: "autocomplete";
    label?: string;
    placeholder?: string;
    noOptionsText?: string;
    loadingText?: string;
    clearText?: string;
    openText?: string;
    closeText?: string;
    options: T[];
    getOptionLabel: (option: T) => string;
    getOptionId: (option: T) => string;
    isOptionEqualToValue?: (option: T, value: T) => boolean;
    onSelect?: (option: T) => void;
    renderOption?: (props: React.HTMLAttributes<HTMLLIElement> & { key: React.Key }, option: T) => ReactNode;
    multiple?: boolean;
    value?: T | T[] | null;
    onChange?: (value: T | T[] | null) => void;
    error?: boolean;
    helperText?: string;
    sx?: SxProps<Theme>;
    groupBy?: (option: T) => string;
    renderValue?: (selected: readonly T[], getItemProps: any) => ReactNode;
    renderInput?: (params: AutocompleteRenderInputParams) => ReactNode;
}

export type SearchInputProps<T = unknown> = {
    searchFn: (params: any) => void;
    searchParams?: unknown;
    enabled?: boolean;
    onSearch: (searchTerm: string) => void;
    searchTerm: string;
} & (SearchTextFieldConfig | SearchAutocompleteConfig<T>);

/**
 * SearchInput component - A unified search component supporting both TextField and Autocomplete variants
 * 
 * Handles search state, debouncing, and result management to reduce code duplication across the app.
 * 
 * @example
 * // TextField variant
 * <SearchInput
 *   variant="text"
 *   searchFn={searchMembers}
 *   searchTerm={searchTerm}
 *   onSearch={setSearchTerm}
 *   placeholder="Search members..."
 * />
 * 
 * @example
 * // Autocomplete variant
 * <SearchInput
 *   variant="autocomplete"
 *   searchFn={searchMembers}
 *   searchTerm={searchTerm}
 *   onSearch={setSearchTerm}
 *   options={searchResults}
 *   getOptionLabel={(m) => m.firstName}
 *   getOptionId={(m) => m.id}
 * />
 */
export function SearchInput<T = unknown>(props: SearchInputProps<T>) {
    const {
        searchFn,
        searchParams = {},
        onSearch,
        searchTerm,
    } = props;

    const variant = ((props as unknown) as { variant?: string }).variant || "text";

    // Determine if search is enabled - default to true when searchTerm is not empty
    const isSearchEnabled = props.enabled ?? (searchTerm.length > 0);

    // Trigger debounced search whenever searchTerm changes
    useDebouncedSearch(
        searchFn,
        { searchString: searchTerm.trim() || undefined, ...(typeof searchParams === 'object' && searchParams !== null ? (searchParams as Record<string, unknown>) : {}) },
        isSearchEnabled,
        SEARCH_DEBOUNCE_DELAY
    );

    // Render TextField variant
    if (variant === "text") {
        const textConfig = props as SearchTextFieldConfig;
        return (
            <TextField
                type="search"
                label={textConfig.label}
                placeholder={textConfig.placeholder || "Suchen..."}
                size={textConfig.size || "small"}
                fullWidth={textConfig.fullWidth !== false}
                value={searchTerm}
                onChange={(e) => onSearch(e.target.value)}
                error={textConfig.error}
                helperText={textConfig.helperText}
                slotProps={{
                    input: {
                        startAdornment: textConfig.startAdornment,
                    },
                }}
                sx={{
                    ...textConfig.sx,
                    '& .MuiIconButton-sizeSmall svg': {
                        color: (theme) => theme.palette.primary.main,
                    },
                }}
            />
        );
    }

    // Render Autocomplete variant
    if (variant === "autocomplete") {
        const acConfig = props as SearchAutocompleteConfig<T>;

        return (
            <Box sx={acConfig.sx}>
                <Autocomplete
                    multiple={acConfig.multiple}
                    options={searchTerm.length > 0 ? acConfig.options : []}
                    getOptionLabel={acConfig.getOptionLabel}
                    isOptionEqualToValue={acConfig.isOptionEqualToValue}
                    value={acConfig.value ?? (acConfig.multiple ? [] : null)}
                    onChange={(_, newValue) => {
                        if (acConfig.onChange) {
                            acConfig.onChange(newValue);
                        }
                        if (!acConfig.multiple && acConfig.onSelect) {
                            acConfig.onSelect(newValue as T);
                        }
                    }}
                    inputValue={searchTerm}
                    onInputChange={(_, newValue) => onSearch(newValue)}
                    noOptionsText={acConfig.noOptionsText || "Keine Optionen gefunden"}
                    loadingText={acConfig.loadingText}
                    clearText={acConfig.clearText}
                    openText={acConfig.openText}
                    closeText={acConfig.closeText}
                    fullWidth
                    groupBy={acConfig.groupBy}
                    renderValue={acConfig.renderValue as any}
                    slotProps={{
                        paper: {
                            sx: {
                                '& .MuiIconButton-sizeSmall svg': {
                                    color: (theme) => theme.palette.primary.main,
                                },
                            },
                        },
                    }}
                    renderInput={acConfig.renderInput || ((params) => (
                        <TextField
                            {...params}
                            label={acConfig.label}
                            placeholder={acConfig.placeholder || "Suchen..."}
                            size="small"
                            error={acConfig.error}
                            helperText={acConfig.helperText}
                            sx={{
                                '& .MuiIconButton-sizeSmall svg': {
                                    color: (theme) => theme.palette.primary.main,
                                },
                            }}
                        />
                    ))}
                    renderOption={(renderProps, option) =>
                        acConfig.renderOption ? (
                            acConfig.renderOption(renderProps, option)
                        ) : (
                            <li {...renderProps}>{acConfig.getOptionLabel(option)}</li>
                        )
                    }
                />
            </Box>
        );
    }

    return null;
}
