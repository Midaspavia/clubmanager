import type {Dispatch, SetStateAction} from "react";
import {Box, Divider, FormControl, InputLabel, MenuItem, Select, Stack, TextField, Typography} from "@mui/material";
import type {Theme} from "@mui/material/styles";
import {getCountryOptions} from "@/data/countryOptions";
import type {EventFormData} from "../types";
import type {EventLocation} from "@/api/model";

const sectionLabelSx = (theme: Theme) => ({
    color: theme.customColors.mutedForeground,
    fontWeight: 600,
    textTransform: "uppercase" as const,
    letterSpacing: 0.8,
    mb: 1,
    display: "block",
});

const {prioritized, other} = getCountryOptions();
const prioritizedCountryItems = prioritized.map(({value, label}) => (
    <MenuItem key={value} value={value}>{label}</MenuItem>
));
const otherCountryItems = other.map(({value, label}) => (
    <MenuItem key={value} value={value}>{label}</MenuItem>
));

type EventLocationFieldsProps = {
    location: EventFormData["location"];
    formErrors: Record<string, string>;
    setFormData: Dispatch<SetStateAction<EventFormData>>;
};

export function EventLocationFields({location, formErrors, setFormData}: Readonly<EventLocationFieldsProps>) {
    const handleLocationChange = (field: keyof EventLocation) => (
        e: React.ChangeEvent<HTMLInputElement>
    ) => {
        setFormData(prev => ({...prev, location: {...prev.location, [field]: e.target.value}}));
    };

    return (
        <Box>
            <Typography variant="caption" sx={sectionLabelSx}>
                Ort
            </Typography>

            <Stack spacing={1.5}>
                <TextField
                    label="Ort/Anlagenname"
                    value={location.name}
                    onChange={handleLocationChange("name")}
                    fullWidth
                    size="small"
                    error={!!formErrors["location.name"]}
                    helperText={formErrors["location.name"]}
                />

                <TextField
                    label="Strasse"
                    value={location.street}
                    onChange={handleLocationChange("street")}
                    fullWidth
                    size="small"
                    error={!!formErrors["location.street"]}
                    helperText={formErrors["location.street"]}
                />

                <Box sx={{display: "grid", gridTemplateColumns: "2fr 1fr", gap: 1.5}}>
                    <TextField
                        label="Stadt"
                        value={location.city}
                        onChange={handleLocationChange("city")}
                        fullWidth
                        size="small"
                        error={!!formErrors["location.city"]}
                        helperText={formErrors["location.city"]}
                    />

                    <TextField
                        label="PLZ"
                        value={location.postcode}
                        onChange={handleLocationChange("postcode")}
                        fullWidth
                        size="small"
                        error={!!formErrors["location.postcode"]}
                        helperText={formErrors["location.postcode"]}
                    />
                </Box>

                <FormControl size="small" fullWidth>
                    <InputLabel id="country-label">Land</InputLabel>
                    <Select
                        labelId="country-label"
                        id="country"
                        value={location.country}
                        label="Land"
                        onChange={(e) =>
                            setFormData(prev => ({...prev, location: {...prev.location, country: e.target.value}}))
                        }
                    >
                        {prioritizedCountryItems}
                        {prioritized.length > 0 && other.length > 0 && (
                            <Divider component="li" key="country-divider" sx={{borderBottomWidth: 5}}/>
                        )}
                        {otherCountryItems}
                    </Select>
                </FormControl>
            </Stack>
        </Box>
    );
}
