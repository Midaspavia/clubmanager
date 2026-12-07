import type {Dispatch, SetStateAction} from "react";
import {Box, Stack, Typography} from "@mui/material";
import type {Theme} from "@mui/material/styles";
import {LocalizationProvider} from "@mui/x-date-pickers/LocalizationProvider";
import {AdapterDayjs} from "@mui/x-date-pickers/AdapterDayjs";
import {DatePicker, TimePicker} from "@mui/x-date-pickers";
import dayjs from "dayjs";
import {createShouldDisableDateFn, createShouldDisableRegistrationDeadlineFn} from "../eventValidation";
import type {EventFormData} from "../types";

const sectionLabelSx = (theme: Theme) => ({
    color: theme.customColors.mutedForeground,
    fontWeight: 600,
    textTransform: "uppercase" as const,
    letterSpacing: 0.8,
    mb: 1,
    display: "block",
});

type EventDateTimeFieldsProps = {
    formData: EventFormData;
    formErrors: Record<string, string>;
    setFormData: Dispatch<SetStateAction<EventFormData>>;
};

export function EventDateTimeFields({formData, formErrors, setFormData}: Readonly<EventDateTimeFieldsProps>) {
    return (
        <Box>
            <Typography variant="caption" sx={sectionLabelSx}>
                Datum und Zeit
            </Typography>

            <LocalizationProvider
                dateAdapter={AdapterDayjs}
                adapterLocale="de"
                localeText={{cancelButtonLabel: "Abbrechen", okButtonLabel: "OK"}}
            >
                <Stack spacing={1.5}>
                    <Box sx={{display: "grid", gridTemplateColumns: "1fr 1fr 1fr", gap: 1.5}}>
                        <DatePicker
                            label="Datum *"
                            value={formData.date ? dayjs(formData.date) : null}
                            onChange={(v) => setFormData(prev => ({...prev, date: v ? v.format("YYYY-MM-DD") : ""}))}
                            shouldDisableDate={createShouldDisableDateFn()}
                            slotProps={{
                                textField: {
                                    size: "small",
                                    error: !!formErrors["date"],
                                    helperText: formErrors["date"],
                                },
                            }}
                        />

                        <TimePicker
                            label="Startzeit *"
                            ampm={false}
                            value={formData.startTime ? dayjs(formData.startTime, "HH:mm") : null}
                            onChange={(v) => setFormData(prev => ({...prev, startTime: v ? v.format("HH:mm") : ""}))}
                            slotProps={{
                                textField: {
                                    size: "small",
                                    fullWidth: true,
                                    error: !!formErrors["startTime"],
                                    helperText: formErrors["startTime"],
                                },
                            }}
                        />

                        <TimePicker
                            label="Endzeit"
                            ampm={false}
                            value={formData.endTime ? dayjs(formData.endTime, "HH:mm") : null}
                            onChange={(v) => setFormData(prev => ({...prev, endTime: v ? v.format("HH:mm") : ""}))}
                            slotProps={{
                                textField: {
                                    size: "small",
                                    fullWidth: true,
                                    error: !!formErrors["endTime"],
                                    helperText: formErrors["endTime"],
                                },
                            }}
                        />
                    </Box>

                    <Box sx={{display: "grid", gridTemplateColumns: "1fr 1fr", gap: 1.5}}>
                        <TimePicker
                            label="Besammlungszeit"
                            ampm={false}
                            value={formData.assemblyTime ? dayjs(formData.assemblyTime, "HH:mm") : null}
                            onChange={(v) => setFormData(prev => ({...prev, assemblyTime: v ? v.format("HH:mm") : ""}))}
                            slotProps={{
                                textField: {
                                    size: "small",
                                    fullWidth: true,
                                    error: !!formErrors["assemblyTime"],
                                    helperText: formErrors["assemblyTime"],
                                },
                            }}
                        />

                        <DatePicker
                            label="Anmeldefrist"
                            value={formData.registrationDeadline ? dayjs(formData.registrationDeadline) : null}
                            onChange={(v) => setFormData(prev => ({...prev, registrationDeadline: v ? v.format("YYYY-MM-DD") : ""}))}
                            shouldDisableDate={createShouldDisableRegistrationDeadlineFn(formData.date)}
                            slotProps={{
                                textField: {
                                    size: "small",
                                    fullWidth: true,
                                    error: !!formErrors["registrationDeadline"],
                                    helperText: formErrors["registrationDeadline"],
                                },
                            }}
                        />
                    </Box>
                </Stack>
            </LocalizationProvider>
        </Box>
    );
}
