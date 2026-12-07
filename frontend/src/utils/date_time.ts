import dayjs, {type Dayjs} from "dayjs";

/**
 * Formats a date string for display in Swiss German locale.
 * @param date The ISO date string to format.
 * @returns A formatted date string or a fallback dash when the value is missing or invalid.
 */
export function formatDate(date?: string): string {
    if (!date) {
        return "-";
    }
    const d = new Date(date);
    if (Number.isNaN(d.getTime())) {
        return "-";
    }
    return d.toLocaleDateString("de-CH", {day: "2-digit", month: "2-digit", year: "numeric"});
}

/**
 * Formats a date-time string for display in Swiss German locale.
 * @param dateTime The ISO date-time string to format.
 * @returns A formatted date-time string or a fallback dash when the value is missing or invalid.
 */
export function formatDateTime(dateTime?: string): string {
    if (!dateTime) {
        return "-";
    }
    const d = new Date(dateTime);
    if (Number.isNaN(d.getTime())) {
        return "-";
    }
    return d.toLocaleString("de-CH", {
        day: "2-digit",
        month: "2-digit",
        year: "numeric",
        hour: "2-digit",
        minute: "2-digit",
        second: "2-digit",
    });
}

const TIME_DISPLAY_LENGTH = 5;

/**
 * Formats a time string for display, appending "Uhr".
 * @param time The time string to format (e.g. "09:30:00").
 * @returns A formatted time string or a fallback dash when the value is missing.
 */
export function formatTime(time?: string): string {
    if (!time) {
        return "-";
    }
    return time.slice(0, TIME_DISPLAY_LENGTH) + " Uhr";
}

/**
 * Converts a time string in "HH:mm" format to total minutes.
 * @param t The time string to convert.
 * @returns The total number of minutes represented by the time string.
 */
export function timeStringToMinutes(t: string): number {
    const [hours, minutes] = t.split(":").map(Number);
    return hours * 60 + minutes;
}

/**
 * Validates if a date is in the past
 * @param date The date to check
 * @returns true if the date is in the past
 */
export const isDateInPast = (date: Dayjs): boolean => {
    const today = dayjs().startOf('day');
    return date.isBefore(today);
};

type DateValidationOptions = {
    earliest: string;
    tooEarly: string;
    allowFuture?: boolean;
    future?: string;
};

/**
 * Validates a date string against an earliest allowed date and optional future restriction.
 * @param value The date string in YYYY-MM-DD format.
 * @param options Validation settings and messages.
 * @returns An error message when invalid, otherwise null.
 */
export function getDateValidationError(value: string, options: DateValidationOptions): string | null {
    if (!value) {
        return null;
    }

    const parsedDate = new Date(`${value}T00:00:00`);
    const today = new Date();
    today.setHours(0, 0, 0, 0);

    if (!options.allowFuture && parsedDate > today) {
        return options.future ?? "Datum kann nicht in der Zukunft liegen";
    }

    const earliestAllowed = new Date(`${options.earliest}T00:00:00`);
    if (parsedDate < earliestAllowed) {
        return options.tooEarly;
    }

    return null;
}
