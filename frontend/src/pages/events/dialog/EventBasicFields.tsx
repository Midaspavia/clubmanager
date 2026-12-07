import React, {useState} from "react";
import type {Member} from "@/api/model";
import {EventType} from "@/api/model";
import {Box, FormControl, InputLabel, MenuItem, Select, Stack, TextField, Typography} from "@mui/material";
import type {Theme} from "@mui/material/styles";
import {OrganizerSelector} from "@/pages/events/selectors/OrganizerSelector";
import {getEventTypeTranslation} from "@/utils/eventTypeTranslations";
import type {EventFormData} from "../types";
import type {Error as ApiError} from "@/api/model/error";

const sectionLabelSx = (theme: Theme) => ({
    color: theme.customColors.mutedForeground,
    fontWeight: 600,
    textTransform: "uppercase" as const,
    letterSpacing: 0.8,
    mb: 1,
    display: "block",
});

type EventBasicFieldsProps = {
    formData: EventFormData;
    formErrors: Record<string, string>;
    initialOrganizer: Member | null;
    isOpen: boolean;
    onInputChange: (e: React.ChangeEvent<HTMLInputElement | HTMLTextAreaElement>) => void;
    onTypeChange: (value: string) => void;
    onOrganizerChange: (member: Member | null, memberId: string) => void;
    onOrganizerError: (error: ApiError) => void;
};

export function EventBasicFields({
    formData,
    formErrors,
    initialOrganizer,
    isOpen,
    onInputChange,
    onTypeChange,
    onOrganizerChange,
    onOrganizerError,
}: Readonly<EventBasicFieldsProps>) {
    const [selectedOrganizer, setSelectedOrganizer] = useState(initialOrganizer);

    return (
        <Box>
            <Typography variant="caption" sx={sectionLabelSx}>
                Grundinformationen
            </Typography>

            <Stack spacing={1.5}>
                <TextField
                    label="Name des Events *"
                    name="name"
                    value={formData.name}
                    onChange={onInputChange}
                    fullWidth
                    size="small"
                    error={!!formErrors["name"]}
                    helperText={formErrors["name"]}
                />

                <TextField
                    label="Beschreibung"
                    name="description"
                    value={formData.description}
                    onChange={onInputChange}
                    fullWidth
                    size="small"
                    multiline
                    rows={3}
                    error={!!formErrors["description"]}
                    helperText={formErrors["description"]}
                />

                <FormControl size="small" fullWidth>
                    <InputLabel>Event-Typ</InputLabel>
                    <Select
                        name="type"
                        value={formData.type}
                        onChange={(e) => onTypeChange(e.target.value)}
                        label="Event-Typ"
                    >
                        <MenuItem value="">
                            <em>Keine Auswahl</em>
                        </MenuItem>
                        {Object.values(EventType).map((type) => (
                            <MenuItem key={type} value={type}>
                                {getEventTypeTranslation(type)}
                            </MenuItem>
                        ))}
                    </Select>
                </FormControl>

                <OrganizerSelector
                    key={`organizer-${isOpen ? "open" : "closed"}`}
                    value={selectedOrganizer}
                    onChange={(member, memberId) => {
                        setSelectedOrganizer(member);
                        onOrganizerChange(member, memberId);
                    }}
                    onError={onOrganizerError}
                    error={!!formErrors["organiserId"]}
                    helperText={formErrors["organiserId"]}
                />
            </Stack>
        </Box>
    );
}
