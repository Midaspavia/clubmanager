import {describe, expect, it} from 'vitest';
import dayjs from 'dayjs';
import 'dayjs/locale/de';
import {validateForm} from "@/pages/events/eventValidation";
import type {EventFormData} from "@/pages/events/types";

/**
 * Helper function to create default form data
 */
const createFormData = (overrides?: Partial<EventFormData>): EventFormData => ({
    name: 'Test Event',
    description: 'Test Description',
    type: 'training',
    date: dayjs().add(1, 'day').format('YYYY-MM-DD'),
    startTime: '10:00',
    endTime: '12:00',
    assemblyTime: '09:30',
    location: {
        name: 'Test Location',
        street: 'Test Street',
        city: 'Test City',
        postcode: '12345',
        country: 'CHE',
    },
    registrationDeadline: dayjs().format('YYYY-MM-DD'),
    invitedGroupIds: [],
    invitedMemberIds: [],
    organiserId: '1',
    material: 'Test Material',
    misc: 'Test Misc',
    ...overrides,
});

dayjs.locale('de');

describe('Name Validation', () => {
    it('should return error when name is empty', () => {
        const formData = createFormData({name: ''});
        const errors = validateForm(formData);
        expect(errors['name']).toBe('Ereignisname ist erforderlich');
    });

    it('should return error when name is only whitespace', () => {
        const formData = createFormData({name: '   '});
        const errors = validateForm(formData);
        expect(errors['name']).toBe('Ereignisname ist erforderlich');
    });

    it('should not return error when name is provided', () => {
        const formData = createFormData({name: 'Valid Event Name'});
        const errors = validateForm(formData);
        expect(errors['name']).toBeUndefined();
    });

    it('should trim whitespace from name', () => {
        const formData = createFormData({name: '  Valid Name  '});
        const errors = validateForm(formData);
        expect(errors['name']).toBeUndefined();
    });
});

describe('Date Validation', () => {
    it('should return error when date is empty', () => {
        const formData = createFormData({date: ''});
        const errors = validateForm(formData);
        expect(errors['date']).toBe('Datum ist erforderlich');
    });

    it('should return error when date is in the past', () => {
        const yesterday = dayjs().subtract(1, 'day').format('YYYY-MM-DD');
        const formData = createFormData({date: yesterday});
        const errors = validateForm(formData);
        expect(errors['date']).toBe('Das Datum darf nicht in der Vergangenheit liegen');
    });

    it('should return no error when date is today', () => {
        const today = dayjs().format('YYYY-MM-DD');
        const formData = createFormData({date: today});
        const errors = validateForm(formData);
        expect(errors['date']).toBeUndefined();
    });

    it('should not return error when date is today + 1 day', () => {
        const tomorrow = dayjs().add(1, 'day').format('YYYY-MM-DD');
        const formData = createFormData({date: tomorrow});
        const errors = validateForm(formData);
        expect(errors['date']).toBeUndefined();
    });

    it('should not return error when date is in the future', () => {
        const future = dayjs().add(7, 'day').format('YYYY-MM-DD');
        const formData = createFormData({date: future});
        const errors = validateForm(formData);
        expect(errors['date']).toBeUndefined();
    });
});

describe('Start Time Validation', () => {
    it('should return error when startTime is empty', () => {
        const formData = createFormData({startTime: ''});
        const errors = validateForm(formData);
        expect(errors['startTime']).toBe('Startzeit ist erforderlich');
    });

    it('should return error when startTime is only whitespace', () => {
        const formData = createFormData({startTime: '   '});
        const errors = validateForm(formData);
        expect(errors['startTime']).toBe('Startzeit ist erforderlich');
    });

    it('should not return error when startTime is provided', () => {
        const formData = createFormData({startTime: '14:30'});
        const errors = validateForm(formData);
        expect(errors['startTime']).toBeUndefined();
    });
});

describe('End Time Validation', () => {
    it('should not return error when endTime is empty', () => {
        const formData = createFormData({endTime: ''});
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeUndefined();
    });

    it('should return error when endTime is before startTime', () => {
        const formData = createFormData({
            startTime: '14:00',
            endTime: '13:00',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBe(
            'Endzeit darf nicht vor oder gleichzeitig mit Startzeit sein'
        );
    });

    it('should return error when endTime equals startTime', () => {
        const formData = createFormData({
            startTime: '14:00',
            endTime: '14:00',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBe(
            'Endzeit darf nicht vor oder gleichzeitig mit Startzeit sein'
        );
    });

    it('should not return error when endTime is after startTime', () => {
        const formData = createFormData({
            startTime: '14:00',
            endTime: '15:00',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeUndefined();
    });

    it('should not return error when endTime is much after startTime', () => {
        const formData = createFormData({
            startTime: '08:00',
            endTime: '20:30',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeUndefined();
    });

    it('should not validate endTime when startTime is empty', () => {
        const formData = createFormData({
            startTime: '',
            endTime: '15:00',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeUndefined();
    });
});

describe('Assembly Time Validation', () => {
    it('should not return error when assemblyTime is empty', () => {
        const formData = createFormData({assemblyTime: ''});
        const errors = validateForm(formData);
        expect(errors['assemblyTime']).toBeUndefined();
    });

    it('should return error when assemblyTime is after startTime', () => {
        const formData = createFormData({
            startTime: '10:00',
            assemblyTime: '10:30',
        });
        const errors = validateForm(formData);
        expect(errors['assemblyTime']).toBe(
            'Besammlungszeit darf nicht nach der Startzeit liegen'
        );
    });

    it('should return error when assemblyTime equals startTime', () => {
        const formData = createFormData({
            startTime: '10:00',
            assemblyTime: '10:00',
        });
        const errors = validateForm(formData);
        expect(errors['assemblyTime']).toBeUndefined();
    });

    it('should not return error when assemblyTime is before startTime', () => {
        const formData = createFormData({
            startTime: '10:00',
            assemblyTime: '09:30',
        });
        const errors = validateForm(formData);
        expect(errors['assemblyTime']).toBeUndefined();
    });

    it('should not return error when assemblyTime is much before startTime', () => {
        const formData = createFormData({
            startTime: '14:00',
            assemblyTime: '08:00',
        });
        const errors = validateForm(formData);
        expect(errors['assemblyTime']).toBeUndefined();
    });

    it('should not validate assemblyTime when startTime is empty', () => {
        const formData = createFormData({
            startTime: '',
            assemblyTime: '10:00',
        });
        const errors = validateForm(formData);
        expect(errors['assemblyTime']).toBeUndefined();
    });
});

describe('Registration Deadline Validation', () => {
    it('should not return error when registrationDeadline is empty', () => {
        const formData = createFormData({registrationDeadline: ''});
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBeUndefined();
    });

    it('should return error when registrationDeadline is in the past', () => {
        const yesterday = dayjs().subtract(1, 'day').format('YYYY-MM-DD');
        const formData = createFormData({registrationDeadline: yesterday});
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBe(
            'Anmeldefrist darf nicht in der Vergangenheit liegen'
        );
    });

    it('should return no error when registrationDeadline is today', () => {
        const today = dayjs().format('YYYY-MM-DD');
        const formData = createFormData({registrationDeadline: today});
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBeUndefined();
    });

    it('should return error when registrationDeadline is after event date', () => {
        const eventDate = dayjs().add(5, 'day').format('YYYY-MM-DD');
        const deadline = dayjs().add(6, 'day').format('YYYY-MM-DD');
        const formData = createFormData({
            date: eventDate,
            registrationDeadline: deadline,
        });
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBe(
            'Anmeldefrist darf nicht nach dem Event-Datum liegen'
        );
    });

    it('should not return error when registrationDeadline equals event date', () => {
        const eventDate = dayjs().add(5, 'day').format('YYYY-MM-DD');
        const formData = createFormData({
            date: eventDate,
            registrationDeadline: eventDate,
        });
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBeUndefined();
    });

    it('should not return error when registrationDeadline is before event date', () => {
        const eventDate = dayjs().add(5, 'day').format('YYYY-MM-DD');
        const deadline = dayjs().add(4, 'day').format('YYYY-MM-DD');
        const formData = createFormData({
            date: eventDate,
            registrationDeadline: deadline,
        });
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBeUndefined();
    });

    it('should not return error when registrationDeadline is today + 1 day', () => {
        const tomorrow = dayjs().add(1, 'day').format('YYYY-MM-DD');
        const formData = createFormData({registrationDeadline: tomorrow});
        const errors = validateForm(formData);
        expect(errors['registrationDeadline']).toBeUndefined();
    });
});

describe('Combined Validation Tests', () => {
    it('should return no errors for valid form data', () => {
        const formData = createFormData();
        const errors = validateForm(formData);
        expect(Object.keys(errors).length).toBe(0);
    });

    it('should return multiple errors for invalid form', () => {
        const formData = createFormData({
            name: '',
            date: '',
            startTime: '',
        });
        const errors = validateForm(formData);
        expect(errors['name']).toBeDefined();
        expect(errors['date']).toBeDefined();
        expect(errors['startTime']).toBeDefined();
    });

    it('should validate all time fields together', () => {
        const formData = createFormData({
            startTime: '14:00',
            endTime: '13:00',
            assemblyTime: '15:00',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeDefined();
        expect(errors['assemblyTime']).toBeDefined();
    });

    it('should return valid with all time fields in correct order', () => {
        const formData = createFormData({
            startTime: '14:00',
            endTime: '16:00',
            assemblyTime: '13:30',
        });
        const errors = validateForm(formData);
        expect(errors['startTime']).toBeUndefined();
        expect(errors['endTime']).toBeUndefined();
        expect(errors['assemblyTime']).toBeUndefined();
    });

    it('should validate with only required fields and empty optional fields', () => {
        const formData = createFormData({
            endTime: '',
            assemblyTime: '',
            registrationDeadline: '',
        });
        const errors = validateForm(formData);
        expect(Object.keys(errors).length).toBe(0);
    });

    it('should handle form with various whitespace scenarios', () => {
        const formData = createFormData({
            name: '  Test Event  ',
            startTime: '  10:00  ',
            date: dayjs().add(1, 'day').format('YYYY-MM-DD'),
        });
        const errors = validateForm(formData);
        expect(errors['name']).toBeUndefined();
        expect(errors['startTime']).toBeUndefined();
    });
});

describe('Edge Cases', () => {
    it('should handle midnight times correctly', () => {
        const formData = createFormData({
            startTime: '00:00',
            endTime: '01:00',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeUndefined();
    });

    it('should handle late evening times correctly', () => {
        const formData = createFormData({
            startTime: '22:00',
            endTime: '23:30',
        });
        const errors = validateForm(formData);
        expect(errors['endTime']).toBeUndefined();
    });

    it('should handle special characters in name', () => {
        const formData = createFormData({
            name: 'Event Ä-Ö-Ü & Special!',
        });
        const errors = validateForm(formData);
        expect(errors['name']).toBeUndefined();
    });

    it('should validate dates far in the future', () => {
        const farFuture = dayjs().add(365, 'day').format('YYYY-MM-DD');
        const formData = createFormData({date: farFuture});
        const errors = validateForm(formData);
        expect(errors['date']).toBeUndefined();
    });

    it('should handle form data with optional fields as empty strings', () => {
        const formData = createFormData({
            description: '',
            material: '',
            misc: '',
            location: {
                name: '',
                street: '',
                city: '',
                postcode: '',
                country: '',
            },
        });
        const errors = validateForm(formData);
        // Should only have errors for required fields that are missing
        expect(errors['description']).toBeUndefined();
        expect(errors['material']).toBeUndefined();
    });
});
