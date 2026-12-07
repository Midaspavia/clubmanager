import dayjs, {type Dayjs} from "dayjs";
import {isDateInPast, timeStringToMinutes} from "@/utils/date_time.ts";
import type {EventFormData} from "./types";

const validateEventDate = (date: string, errors: Record<string, string>) => {
    if (!date) {
        errors['date'] = 'Datum ist erforderlich';
        return;
    }
    const selectedDate = dayjs(date);
    const today = dayjs().startOf('day');
    if (selectedDate.isBefore(today)) {
        errors['date'] = 'Das Datum darf nicht in der Vergangenheit liegen';
    }
};

const validateEventTimeRange = (startTime: string, endTime: string, errors: Record<string, string>) => {
    if (!endTime || !startTime) {
        return;
    }
    const startMinutes = timeStringToMinutes(startTime);
    const endMinutes = timeStringToMinutes(endTime);
    if (endMinutes <= startMinutes) {
        errors['endTime'] = 'Endzeit darf nicht vor oder gleichzeitig mit Startzeit sein';
    }
};

const validateEventAssemblyTime = (assemblyTime: string, startTime: string, errors: Record<string, string>) => {
    if (!assemblyTime || !startTime) {
        return;
    }
    const assemblyMinutes = timeStringToMinutes(assemblyTime);
    const startMinutes = timeStringToMinutes(startTime);
    if (assemblyMinutes > startMinutes) {
        errors['assemblyTime'] = 'Besammlungszeit darf nicht nach der Startzeit liegen';
    }
};

const validateEventRegistrationDeadline = (registrationDeadline: string, date: string, errors: Record<string, string>) => {
    if (!registrationDeadline) {
        return;
    }
    const deadline = dayjs(registrationDeadline);
    const today = dayjs().startOf('day');
    if (deadline.isBefore(today)) {
        errors['registrationDeadline'] = 'Anmeldefrist darf nicht in der Vergangenheit liegen';
        return;
    }
    if (!date) {
        return;
    }
    const selectedDate = dayjs(date);
    if (deadline.isAfter(selectedDate)) {
        errors['registrationDeadline'] = 'Anmeldefrist darf nicht nach dem Event-Datum liegen';
    }
};

const validateEventDateAndTime = (
    date: string,
    startTime: string,
    endTime: string,
    assemblyTime: string,
    registrationDeadline: string
): Record<string, string> => {
    const errors: Record<string, string> = {};
    validateEventDate(date, errors);
    validateEventTimeRange(startTime, endTime, errors);
    validateEventAssemblyTime(assemblyTime, startTime, errors);
    validateEventRegistrationDeadline(registrationDeadline, date, errors);
    return errors;
};

export const createShouldDisableDateFn = () => (date: Dayjs): boolean => {
    return isDateInPast(date);
};

export const createShouldDisableRegistrationDeadlineFn = (eventDate?: string) => (date: Dayjs): boolean => {
    const today = dayjs().startOf('day');
    if (date.isBefore(today)) {
        return true;
    }
    if (eventDate) {
        return date.isAfter(dayjs(eventDate));
    }
    return false;
};

export const validateForm = (formData: EventFormData): Record<string, string> => {
    const errors: Record<string, string> = {};

    const name = formData.name.trim();
    const date = formData.date.trim();
    const startTime = formData.startTime.trim();
    const endTime = formData.endTime.trim();
    const assemblyTime = formData.assemblyTime.trim();
    const registrationDeadline = formData.registrationDeadline.trim();

    if (!name) {
        errors['name'] = 'Ereignisname ist erforderlich';
    }

    const dateTimeErrors = validateEventDateAndTime(date, startTime, endTime, assemblyTime, registrationDeadline);

    if (!startTime && !dateTimeErrors['startTime']) {
        errors['startTime'] = 'Startzeit ist erforderlich';
    }

    return {...errors, ...dateTimeErrors};
};
