import React, {useEffect, useMemo, useRef} from 'react'
import type {Member, MemberGender} from "@/api/model"
import {useCreateMember, useUpdateMember} from "@/api/generated/mitgliederverwaltung"
import {GuardianDropDown} from "@/pages/members/GuardianDropDown";
import {hasFormDataChanges, validateField} from "@/utils/form"
import {getDateValidationError} from "@/utils/date_time"
import {useDialogForm} from "@/hooks/useDialogForm"
import {
    Box,
    Button,
    Dialog,
    DialogTitle,
    Divider,
    FormControl,
    InputLabel,
    MenuItem,
    Select,
    TextField,
    Typography,
} from '@mui/material';
import {useTheme} from "@mui/material/styles";
import {DatePicker} from '@mui/x-date-pickers/DatePicker';
import dayjs, { Dayjs } from 'dayjs';
import countries from "i18n-iso-countries"
import {prioritizeOptions} from "@/utils/prioritizeOptions"
import {
    getCountryDialCodeFromCountryCodeOrNameOrFlagEmoji as getPhonePrefix,
    getCountryFlagEmojiFromCountryCode as getCountryFlagEmoji
} from "country-codes-flags-phone-codes"
import {getCountryOptions} from "@/data/countryOptions";
import {LocalizationProvider} from "@mui/x-date-pickers/LocalizationProvider";
import {AdapterDayjs} from "@mui/x-date-pickers/AdapterDayjs";
import {DialogErrorAlert} from "@/components/DialogErrorAlert";
import {getErrorMessage} from "@/utils/errorHandler.ts";
import {CountryFlag} from "@/components/CountryFlag.tsx";

/**
 * Validation regex patterns
 */
const EMAIL_REGEX = /^[a-z0-9._+-]+@[a-z0-9.-]+\.[a-z]{2,}$/i
const AHV_REGEX = /^756\.\d{4}\.\d{4}\.\d{2}$/
// https://regex101.com/?regex=%5E%5BA-Za-z0-9%5C-%5Cs%5D%7B1%2C8%7D%24&testString=&flags=u&flavor=javascript&delimiter=%2F
const POSTCODE_REGEX = /^[A-Za-z0-9\-\s]{1,8}$/u
// https://regex101.com/?regex=%5E%5B%5Cd%5Cs%5C-%5C%28%5C%29%5C.%5D%7B7%2C20%7D%24&testString=&flags=u&flavor=javascript&delimiter=%2F
const PHONE_REGEX = /^[\d\s\-().]{7,20}$/u

const CITY_LENGTH = 100
const EARLIEST_ALLOWED_DATE = '1900-01-01'


/**
 * Country options for the country select input, with prioritized countries at the top.
 */
const {prioritized, other, all} = getCountryOptions();
// Prebuild MenuItems elements to prevent rebuilds on every keystroke
const prioritizedCountryItems = prioritized.map(({value, label}) => (
    <MenuItem key={value} value={value}>{label}</MenuItem>
))
const otherCountryItems = other.map(({value, label}) => (
    <MenuItem key={value} value={value}>{label}</MenuItem>
))

/**
 * Nationality options for the nationality select input, with Swiss permits and prioritized countries at the top.
 */
const swissPermits = [
    {value: 'CHC', label: 'CHC - Aufenthaltserlaubnis C'},
    {value: 'CHB', label: 'CHB - Aufenthaltserlaubnis B'}
]
const prioritizedNationalityItems = prioritized.concat(swissPermits).map(({value, label}) => (
    <MenuItem key={value} value={value}>{label}</MenuItem>
))

/**
 * Phone prefix options for the phone prefix select input, with prioritized countries at the top.
 */
const prioPrefixes = prioritized.map(country =>
    getPhonePrefix(
        countries.alpha3ToAlpha2(country.value) ?? ''
    )
).filter((v): v is string => v !== null && v.trim().length > 0) // remove null values and empty strings

const phonePrefixes = prioritizeOptions(
    all
        .map(({ value: alpha3Code }) => {
            const alpha2Code = countries.alpha3ToAlpha2(alpha3Code) ?? ''
            const prefixes = (getPhonePrefix(alpha2Code) ?? '').trim()
            return {
                alpha2Code,
                value: prefixes,
                label: prefixes,
                emoji: getCountryFlagEmoji(alpha2Code)
            }
        })
        .filter(({value}) => value.length > 0),
    prioPrefixes,
)

const prioPhonePrefixOptions = phonePrefixes.filter(({value}) => prioPrefixes.includes(value))
const otherPhonePrefixOptions = phonePrefixes.filter(({value}) => !prioPrefixes.includes(value))

const prioPhonePrefixItems = prioPhonePrefixOptions.map(phonePrefixItem)
const otherPhonePrefixItems = otherPhonePrefixOptions.map(phonePrefixItem)

// Function to construct a dropdown item for a phone prefix. Parameters are of the same type as one phonePrefix object
function phonePrefixItem({alpha2Code, value, label, emoji}: typeof phonePrefixes[number]) {
    return (
        <MenuItem key={`${alpha2Code}-${value}`} value={value}>
            <Box
                sx={{
                    display: "grid",
                    gridTemplateColumns: "minmax(0, 1fr) minmax(0, 1fr) minmax(0, 2fr)",
                    gap: 1,
                    width: "100%"
                }}
            >
                <Box sx={{
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center"
                }}>
                    <CountryFlag countryCode={alpha2Code} emoji={emoji} />
                </Box>
                <Typography>{alpha2Code}</Typography>
                <Typography>{label}</Typography>
            </Box>
        </MenuItem>
    )
}

const phonePrefixMap = new Map(phonePrefixes.map((option) => [option.value, option]))

/**
 * Normalized list of all selectable dial prefixes, sorted longest-first
 * so prefix matching prefers the most specific country code.
 */
const normalizedPhonePrefixes = Array.from(phonePrefixMap.keys())
    .map((prefix) => normalizePhonePrefix(prefix))
    .filter((prefix) => prefix.length > 0)
    .sort((a, b) => b.length - a.length)

/**
 * Form data type derived from Member model, with all fields as strings.
 */
export type MemberFormData = ReturnType<typeof getInitialFormData>

/**
 * Normalizes a dial prefix so comparisons work regardless of whitespace formatting.
 */
function normalizePhonePrefix(prefix: string): string {
    return prefix.trim().replaceAll(/\s+/g, '')
}

/**
 * Splits a stored phone value into international dial prefix and local number.
 * Prefers known dropdown prefixes and falls back to a generic +NNN prefix pattern.
 */
function splitPhonePrefixFromPhone(phone?: string): { phonePrefix: string, phone: string } {
    const rawPhone = (phone ?? '').trim()
    if (!rawPhone) {
        return {phonePrefix: '', phone: ''}
    }

    const normalizedPhone = normalizePhone(rawPhone)

    // First, try to match against known prefixes (sorted longest-first for specificity)
    const matchedPrefix = normalizedPhonePrefixes.find((prefix) => normalizedPhone.startsWith(prefix))
    if (matchedPrefix) {
        return {
            phonePrefix: matchedPrefix,
            phone: normalizedPhone.slice(matchedPrefix.length)
        }
    }

    // Fallback: Try to match any +XX or +XXX prefix from known prefixes by testing each one
    // This handles cases where the normalized prefix might not be in normalizedPhonePrefixes
    for (const prefixOption of phonePrefixes) {
        const normalizedPrefixOption = normalizePhonePrefix(prefixOption.value)
        if (normalizedPhone.startsWith(normalizedPrefixOption)) {
            return {
                phonePrefix: normalizedPrefixOption,
                phone: normalizedPhone.slice(normalizedPrefixOption.length)
            }
        }
    }

    // Last resort: match any +prefix pattern, but limit to 2 digits initially
    // (most country dial codes are 1-2 digits, with few being 3 digits)
    const fallbackPrefixMatch = /^\+\d{2}/.exec(normalizedPhone)
    if (fallbackPrefixMatch) {
        return {
            phonePrefix: fallbackPrefixMatch[0],
            phone: normalizedPhone.slice(fallbackPrefixMatch[0].length)
        }
    }

    return {phonePrefix: '', phone: rawPhone}
}

/**
 * Utility function to convert Member data into form data format.
 * @param initialData Optional initial Member data to populate the form with.
 * @returns An object containing form data with all fields as strings.
 */
export const getInitialFormData = (initialData?: Partial<Member>) => {
    const splitPhone = splitPhonePrefixFromPhone(initialData?.phone)

    return {
        firstName: initialData?.firstName || '',
        lastName: initialData?.lastName || '',
        birthDate: initialData?.birthDate || '',
        email: initialData?.email || '',
        street: initialData?.address?.street || '',
        city: initialData?.address?.city || '',
        country: initialData?.address?.country || '',
        phonePrefix: splitPhone.phonePrefix.trim(),
        phone: splitPhone.phone.trim(),
        postcode: initialData?.address?.postcode || '',
        dateOfJoining: initialData?.joinDate || '',
        ahv: initialData?.ahv || '',
        licenseNumber: initialData?.licenseNumber || '',
        gender: initialData?.gender || '',
        guardian: initialData?.guardian || '',
        comment: initialData?.comment || '',
        nationality: initialData?.nationality || ''
    }
}

/**
 * Utility function to validate form data and return an object containing any validation errors.
 * @param formData The form data to validate.
 * @returns An object where keys are field names and values are error messages for fields that failed validation.
 */
export const validateForm = (formData: MemberFormData) => {
    const errors: Record<string, string> = {}

    const nameFields = [
        {key: 'firstName', value: formData.firstName.trim(), label: 'Vorname'},
        {key: 'lastName', value: formData.lastName.trim(), label: 'Nachname'},
    ] as const

    for (const field of nameFields) {
        const nameError = getNameValidationError(field.value, field.label)
        if (nameError) {
            errors[field.key] = nameError
        }
    }

    const email = formData.email.trim()
    if (!email) {
        errors.email = 'Email ist erforderlich'
    } else if (!EMAIL_REGEX.test(email)) {
        errors.email = 'Ungültige Email-Adresse'
    }

    validateField(normalizePhone(formData.phone.trim()), PHONE_REGEX, 'Ungültige Telefon Nummer', errors, 'phone')
    validateField(formData.ahv.trim(), AHV_REGEX, 'AHV muss im Format 756.XXXX.XXXX.XX sein', errors, 'ahv')
    validateField(formData.postcode.trim(), POSTCODE_REGEX, 'Postleitzahl darf keine Schriftzeichen enthalten', errors, 'postcode')

    if (formData.city.trim().length > CITY_LENGTH) {
        errors.city = `Stadt darf nicht mehr als ${CITY_LENGTH} Zeichen enthalten`
    }

    // Date validations
    const birthDateError = getDateValidationError(formData.birthDate, {
        earliest: EARLIEST_ALLOWED_DATE,
        tooEarly: 'Geburtsdatum darf nicht vor 1900 liegen',
        future: 'Geburtsdatum kann nicht in der Zukunft liegen'
    })

    if (birthDateError) {
        errors.birthDate = birthDateError
    }

    const joinDateError = getDateValidationError(formData.dateOfJoining, {
        earliest: EARLIEST_ALLOWED_DATE,
        tooEarly: 'Eintrittsdatum darf nicht vor 1900 liegen',
        allowFuture: true
    })

    if (joinDateError) {
        errors.dateOfJoining = joinDateError
    }

    return errors
}

/**
 * Normalizes a local phone number (phone prefix is already stripped)
 *
 * Removes the default (0), which people sometimes use when declaring phone number with the prefix.
 * Also removes any whitespaces, dashes '-', dots '.', braces '(' ')'.
 */
function normalizePhone(phone: string): string {
    return phone
        .trim()
        .replaceAll("(0)", "")
        .replaceAll(/[\s\-.()]/g, "")
}

/**
 * Utility function to validate name fields (first name and last name) and return an error message if validation fails.
 * @param value The name value to validate.
 * @param label The label of the field (used in error messages).
 * @returns An error message if validation fails, or null if validation passes.
 */
function getNameValidationError(value: string, label: string): string | null {
    if (!value) {
        return `${label} ist erforderlich`
    }
    if (value.length < 2) {
        return `${label} muss mindestens 2 Zeichen lang sein`
    }
    return null
}

const isBeforeEarliest = (date: Dayjs, earliest: string): boolean =>
    date.isBefore(dayjs(earliest).startOf('day'))

const isAfterToday = (date: Dayjs): boolean =>
    date.isAfter(dayjs().startOf('day'))

// For birthDate: must be between 1900 and today
const shouldDisableBirthDate = (date: Dayjs): boolean =>
    isAfterToday(date) || isBeforeEarliest(date, EARLIEST_ALLOWED_DATE)

// For joinDate: must be after 1960-01-01, can be in the future
const shouldDisableJoinDate = (date: Dayjs): boolean =>
    isBeforeEarliest(date, EARLIEST_ALLOWED_DATE)

/**
 * Component for creating or editing a member. Displays a dialog with a form for member details.
 * @param dialogTitle The title to display on the dialog.
 * @param mode Whether the dialog is in 'create' or 'edit' mode.
 * @param isOpen Whether the dialog is currently open.
 * @param onClose Callback function to call when the dialog is closed.
 * @param initialData Optional initial member data to populate the form with (used in edit mode).
 * @param memberId The ID of the member being edited (required in edit mode).
 */
export interface MemberDialogProps {
    readonly dialogTitle: string;
    readonly mode: 'create' | 'edit';
    readonly isOpen?: boolean;
    readonly onClose?: (saved: boolean) => void;
    readonly onSuccess?: (message: string) => void;
    readonly initialData?: Partial<Member>;
    readonly memberId?: string;
}

/**
 * MemberDialog component for creating or editing a member. Displays a dialog with a form for member details.
 * Handles form state, validation, and API interactions for creating/updating members.
 * @param props The props for the MemberDialog component.
 * @returns A React element representing the MemberDialog.
 */
export function MemberDialog(
    {
        dialogTitle,
        mode,
        isOpen = false,
        onClose,
        onSuccess,
        initialData,
        memberId
    }: MemberDialogProps) {

    // Local variable to track if the member was saved, used to determine the parameter passed to onClose callback
    let saved = false

    /**
     * State and refs for managing form data, errors, and modal visibility.
     */
    const modalRef = useRef<HTMLDialogElement>(null)
    const initialFormData = useMemo(() => getInitialFormData(initialData), [initialData])

    /**
     * Mutations for creating and updating members.
     */
    const createMutation = useCreateMember()
    const updateMutation = useUpdateMember()

    /**
     * Custom hook for managing form state, including form data, validation errors, backend errors, and input change handling.
     */
    const {
        formData,
        setFormData,
        setFormErrors,
        setBackendErrors,
        handleInputChange: baseHandleInputChange,
        resetForm,
        formErrors,
        backendErrors
    } = useDialogForm(initialFormData, mode === 'create' ? createMutation.reset : updateMutation.reset);

    /**
     * Derived state for whether the form submission is pending, and the response data,
     * based on the current mode (create or edit).
     */
    const isPending = mode === 'create' ? createMutation.isPending : updateMutation.isPending

    // Reset form data and current guardian member when initialData changes
    // (e.g. when opening the dialog for a different member).
    useEffect(() => {
        setFormData(initialFormData)
    }, [initialFormData])

    // Handle modal open/close
    useEffect(() => {
        if (isOpen && modalRef.current) {
            modalRef.current.showModal()
        } else if (!isOpen && modalRef.current) {
            modalRef.current.close()
        }
    }, [isOpen])

    // Close the modal and reset form state when the modal is closed.
    const closeModal = () => {
        if (modalRef.current) {
            modalRef.current.close()
        }
        resetForm(getInitialFormData())
        if (saved) {
            onClose?.(true)
        } else {
            onClose?.(false)
        }
    }

    const handleGuardianChange = (guardian: Member | null) => {
        baseHandleInputChange({
            target: {
                name: 'guardian',
                value: guardian?.id ?? null
            }
        })
    }

    /**
     * Event handler for form submission.
     * Validates form data, and if valid, calls the appropriate mutation to create or update the member.
     * Handles success and error cases for the API calls.
     */
    const handleSubmit: React.SubmitEventHandler<HTMLFormElement> = e => {
        e.preventDefault()

        // Validate form
        const errors = validateForm(formData)
        setFormErrors(errors)
        setBackendErrors([])

        if (Object.keys(errors).length > 0) {
            return
        }

        // before submitting concatenate phone with phone prefix
        const fullPhone = `${formData.phonePrefix} ${formData.phone}`.trim()

        const member: Member = {
            firstName: formData.firstName.trim(),
            lastName: formData.lastName.trim(),
            email: formData.email.trim(),
            phone: fullPhone || undefined,
            ahv: formData.ahv.trim() || undefined,
            licenseNumber: formData.licenseNumber.trim() || undefined,
            birthDate: formData.birthDate || undefined,
            joinDate: formData.dateOfJoining || undefined,
            gender: formData.gender as MemberGender || undefined,
            guardian: formData.guardian || undefined,
            comment: formData.comment.trim() || undefined,
            nationality: formData.nationality.trim() || undefined,
            address: {
                street: formData.street.trim() || undefined,
                city: formData.city.trim() || undefined,
                postcode: formData.postcode.trim() || undefined,
                country: formData.country.trim() || undefined
            }
        }

        if (mode === 'create') {
            createMutation.mutate(
                {data: member},
                {
                    onSuccess: () => {
                        onSuccess?.(`Mitglied erstellt: ${member.firstName} ${member.lastName}`);
                        setFormData(getInitialFormData())
                        saved = true
                        closeModal()
                    },
                    onError: (error) => {
                        setBackendErrors([getErrorMessage(error)])
                    }
                }
            )
        } else {
            if (!memberId) {
                setBackendErrors(['Mitglied ID fehlt für Bearbeitung'])
                return
            }
            updateMutation.mutate(
                {id: memberId, data: member},
                {
                    onSuccess: () => {
                        onSuccess?.(`Mitglied aktualisiert: ${member.firstName} ${member.lastName}`);
                        saved = true
                        closeModal()
                    },
                    onError: (error) => {
                        setBackendErrors([getErrorMessage(error)])
                    }
                }
            )
        }
    }

    const isEditSubmitDisabled = mode === 'edit' && !hasFormDataChanges(formData, initialFormData)

    const theme = useTheme()
    const colors = theme.customColors

    return (
        <Dialog open={isOpen} onClose={closeModal} maxWidth="sm" fullWidth
                sx={{
                    "& .MuiDialog-paper": {
                        p: 0,
                        borderRadius: 2,
                        width: "min(600px, 94vw)",
                        maxHeight: "90vh",
                        display: "flex",
                        flexDirection: "column"
                    }
                }}>
            <Box sx={{background: colors.cardForeground, px: 3, py: 2, flexShrink: 0}}>
                <DialogTitle sx={{p: 0, color: colors.cardBackground}}>
                    {dialogTitle}
                </DialogTitle>
            </Box>

            <form onSubmit={handleSubmit} noValidate style={{display: 'flex', flexDirection: 'column', flex: 1, minHeight: 0}}>
                <Box sx={{
                    px: 3,
                    py: 3,
                    display: "flex",
                    flexDirection: "column",
                    gap: 2,
                    overflowY: "auto",
                    flex: 1,
                    minHeight: 0
                }}>
                    {/* Personal Info */}
                    <div className="grid grid-cols-2 gap-4">
                        <TextField
                            label="Vorname" name="firstName"
                            value={formData.firstName} onChange={baseHandleInputChange}
                            required fullWidth
                            error={!!formErrors["firstName"]}
                            helperText={formErrors["firstName"]}
                            size="small"
                        />

                        <TextField
                            label="Nachname" name="lastName"
                            value={formData.lastName} onChange={baseHandleInputChange}
                            required fullWidth
                            error={!!formErrors["lastName"]}
                            helperText={formErrors["lastName"]}
                            size="small"
                        />
                    </div>

                    <div className="grid grid-cols-2 gap-4">
                        <LocalizationProvider
                            dateAdapter={AdapterDayjs}
                            adapterLocale="de"
                            localeText={{
                                cancelButtonLabel: "Abbrechen",
                                okButtonLabel: "OK",
                            }}>
                            <DatePicker
                                label="Geburtsdatum"
                                value={formData.birthDate ? dayjs(formData.birthDate) : null}
                                onChange={(newValue) => {
                                    baseHandleInputChange({
                                        target: {
                                            name: 'birthDate',
                                            value: newValue ? newValue.format('YYYY-MM-DD') : ''
                                        }
                                    })
                                }}
                                shouldDisableDate={shouldDisableBirthDate}
                                slotProps={{textField: {
                                        fullWidth: true,
                                        error: !!formErrors['birthDate'],
                                        helperText: formErrors['birthDate'],
                                        size: "small"
                                    }}}
                            />
                        </LocalizationProvider>

                        <FormControl fullWidth size="small">
                            <InputLabel id="gender-label">Geschlecht</InputLabel>
                            <Select
                                labelId="gender-label" id="gender" name="gender"
                                value={formData.gender} label="Geschlecht" onChange={baseHandleInputChange}
                            >
                                <MenuItem value={"male"}>Männlich</MenuItem>
                                <MenuItem value={"female"}>Weiblich</MenuItem>
                                <MenuItem value="other">Divers</MenuItem>
                            </Select>
                        </FormControl>
                    </div>

                    {/* Contact Info */}
                    <TextField
                        label="Email" type="text" name="email"
                        value={formData.email} onChange={baseHandleInputChange}
                        required fullWidth
                        slotProps={{htmlInput: {inputMode: "email"}}}
                        error={!!formErrors["email"]}
                        helperText={formErrors["email"]}
                        size="small"
                    />

                    <div className="grid gap-4 w-full" style={{gridTemplateColumns: "1fr 2fr"}}>
                        <FormControl fullWidth size="small">
                            <InputLabel id="phone-prefix-label">Vorwahl</InputLabel>
                            <Select
                                labelId="phone-prefix-label" id="phone-prefix" name="phonePrefix"
                                value={formData.phonePrefix} label="phone-prefix" onChange={baseHandleInputChange}
                                renderValue={(selected) => {
                                    const selectedPrefix = String(selected)

                                    if (!selectedPrefix) {
                                        return 'Keine Vorwahl'
                                    }

                                    const selectedOption = phonePrefixMap.get(selectedPrefix)
                                    if (!selectedOption) {
                                        return selectedPrefix
                                    }

                                    return (
                                        <Box sx={{
                                            display: "flex",
                                            alignItems: "center",
                                            gap: 1
                                        }}>
                                            <Box sx={{ display: "flex", alignItems: "center" }}>
                                                <CountryFlag countryCode={selectedOption.alpha2Code} emoji={selectedOption.emoji} />
                                            </Box>
                                            <span>{selectedOption.alpha2Code} {selectedOption.label}</span>
                                        </Box>
                                    )
                                }}
                            >
                                <MenuItem value=''>Keine Vorwahl</MenuItem>
                                {prioPhonePrefixItems}
                                {prioPhonePrefixItems.length > 0 && otherPhonePrefixItems.length > 0 &&
                                    <Divider component="li" key="phonePrefix-divider" sx={{borderBottomWidth: 5}}/>
                                }
                                {otherPhonePrefixItems}
                            </Select>
                        </FormControl>

                        <TextField
                            label="Telefon Nr." type="tel" name="phone"
                            value={formData.phone} onChange={baseHandleInputChange}
                            fullWidth
                            error={!!formErrors["phone"]}
                            helperText={formErrors["phone"]}
                            size="small"
                        />
                    </div>

                    {/* Address */}
                    <div className="grid grid-cols-2 gap-4">
                        <TextField
                            label="Strasse" name="street"
                            value={formData.street} onChange={baseHandleInputChange}
                            fullWidth
                            error={!!formErrors["street"]}
                            helperText={formErrors["street"]}
                            size="small"
                        />

                        <FormControl fullWidth size="small">
                            <InputLabel id="country-label">Land</InputLabel>
                            <Select
                                labelId="country-label" id="country" name="country"
                                value={formData.country} label="country" onChange={baseHandleInputChange}
                            >
                                {prioritizedCountryItems}
                                {prioritized.length > 0 && other.length > 0 &&
                                    <Divider component="li" key="country-divider" sx={{borderBottomWidth: 5}}/>
                                }
                                {otherCountryItems}
                            </Select>
                        </FormControl>
                    </div>

                    <div className="grid grid-cols-2 gap-4">
                        <TextField
                            label="Postleitzahl" name="postcode"
                            value={formData.postcode} onChange={baseHandleInputChange}
                            fullWidth
                            error={!!formErrors["postcode"]}
                            helperText={formErrors["postcode"]}
                            size="small"
                        />
                        <TextField
                            label="Stadt" name="city"
                            value={formData.city} onChange={baseHandleInputChange}
                            fullWidth
                            error={!!formErrors["city"]}
                            helperText={formErrors["city"]}
                            size="small"
                        />
                    </div>

                    {/* Nationality and Residence Status */}
                    <FormControl fullWidth size="small">
                        <InputLabel id="nationality-label">Nationalität / Aufenthaltstatus</InputLabel>
                        <Select
                            labelId="nationality-label" id="nationality" name="nationality"
                            value={formData.nationality} label="Nationalität / Aufenthaltstatus" onChange={baseHandleInputChange}
                        >
                            <MenuItem value=''>Keine Angabe</MenuItem>
                            {prioritizedNationalityItems}
                            {prioritizedNationalityItems.length > 0 && otherCountryItems.length > 0 &&
                                <Divider component="li" key="nationality-country-divider" sx={{borderBottomWidth: 5}}/>
                            }
                            {otherCountryItems}
                        </Select>
                    </FormControl>

                    {/* Membership Info */}
                    <div className="grid grid-cols-2 gap-4">
                        <LocalizationProvider
                            dateAdapter={AdapterDayjs}
                            adapterLocale="de"
                            localeText={{
                                cancelButtonLabel: "Abbrechen",
                                okButtonLabel: "OK",
                            }}>
                            <DatePicker
                                label="Eintrittsdatum"
                                value={formData.dateOfJoining ? dayjs(formData.dateOfJoining) : null}
                                onChange={(newValue) => {
                                    baseHandleInputChange({
                                        target: {
                                            name: 'dateOfJoining',
                                            value: newValue ? newValue.format('YYYY-MM-DD') : ''
                                        }
                                    })
                                }}
                                shouldDisableDate={shouldDisableJoinDate}
                                slotProps={{textField: {
                                        fullWidth: true,
                                        error: !!formErrors['dateOfJoining'],
                                        helperText: formErrors['dateOfJoining'],
                                        size: "small"
                                    }}}
                            />
                        </LocalizationProvider>
                        <TextField
                            label="AHV Nr." name="ahv"
                            value={formData.ahv} onChange={baseHandleInputChange}
                            fullWidth
                            error={!!formErrors["ahv"]}
                            helperText={formErrors["ahv"]}
                            size="small"
                        />
                    </div>

                    <TextField
                        label="Lizenznummer" name="licenseNumber"
                        value={formData.licenseNumber} onChange={baseHandleInputChange}
                        fullWidth
                        error={!!formErrors["licenseNumber"]}
                        helperText={formErrors["licenseNumber"]}
                        size="small"
                    />

                    <Box sx={{display: "flex", alignItems: "center", gap: 2, pt: 1}}>
                        <GuardianDropDown
                            selectedGuardianId={formData.guardian}
                            onChange={handleGuardianChange}
                            disabled={isPending}
                        />
                    </Box>

                    <TextField
                        label="Bemerkung" name="comment"
                        value={formData.comment} onChange={baseHandleInputChange}
                        fullWidth multiline minRows={2} maxRows={6}
                        size="small"
                    />

                    {/* Error Display */}
                    <DialogErrorAlert errors={backendErrors} />
                </Box>

                <Box
                    sx={{
                        px: 3,
                        py: 1.5,
                        borderTop: `1px solid ${colors.border}`,
                        backgroundColor: colors.cardBackground,
                        display: "flex",
                        gap: 1.5,
                        flexShrink: 0,
                    }}
                >
                    <Button type="submit" disabled={isPending || isEditSubmitDisabled} variant="contained">
                        {mode === 'create' ? 'Mitglied erstellen' : 'Änderungen speichern'}
                    </Button>
                    <Button type="button" onClick={closeModal} variant="outlined">
                        Abbrechen
                    </Button>
                </Box>
            </form>
        </Dialog>
    )
}
