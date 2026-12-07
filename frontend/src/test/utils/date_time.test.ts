import { describe, it, expect } from 'vitest';
import {
    formatDate,
    formatDateTime,
    formatTime,
    timeStringToMinutes,
    isDateInPast,
    getDateValidationError,
} from '@/utils/date_time';
import dayjs from 'dayjs';

describe('date_time utilities', () => {
    describe('formatDate', () => {
        it('should format a valid date string in Swiss German locale', () => {
            const result = formatDate('2026-06-03');
            expect(result).toBe('03.06.2026');
        });

        it('should return dash for undefined date', () => {
            const result = formatDate(undefined);
            expect(result).toBe('-');
        });

        it('should return dash for empty string', () => {
            const result = formatDate('');
            expect(result).toBe('-');
        });

        it('should return dash for invalid date', () => {
            const result = formatDate('invalid-date');
            expect(result).toBe('-');
        });

        it('should handle different date formats', () => {
            const result = formatDate('2000-01-01');
            expect(result).toBe('01.01.2000');
        });

        it('should handle leap year dates', () => {
            const result = formatDate('2024-02-29');
            expect(result).toBe('29.02.2024');
        });
    });

    describe('formatDateTime', () => {
        it('should format a valid ISO datetime string', () => {
            const result = formatDateTime('2026-06-03T14:30:45');
            expect(result).toMatch('03.06.2026, 14:30:45');
        });

        it('should return dash for undefined datetime', () => {
            const result = formatDateTime(undefined);
            expect(result).toBe('-');
        });

        it('should return dash for empty string', () => {
            const result = formatDateTime('');
            expect(result).toBe('-');
        });

        it('should return dash for invalid datetime', () => {
            const result = formatDateTime('not-a-date');
            expect(result).toBe('-');
        });

        it('should handle datetime with timezone', () => {
            const result = formatDateTime('2026-06-03T14:30:45Z');
            expect(result).toMatch('03.06.2026');
        });
    });

    describe('formatTime', () => {
        it('should format a time string with Uhr suffix', () => {
            const result = formatTime('09:30:00');
            expect(result).toBe('09:30 Uhr');
        });

        it('should return dash for undefined time', () => {
            const result = formatTime(undefined);
            expect(result).toBe('-');
        });

        it('should return dash for empty string', () => {
            const result = formatTime('');
            expect(result).toBe('-');
        });

        it('should handle 24-hour format', () => {
            const result = formatTime('23:59:00');
            expect(result).toBe('23:59 Uhr');
        });

        it('should handle midnight', () => {
            const result = formatTime('00:00:00');
            expect(result).toBe('00:00 Uhr');
        });
    });

    describe('timeStringToMinutes', () => {
        it('should convert time string to minutes', () => {
            const result = timeStringToMinutes('02:30');
            expect(result).toBe(150);
        });

        it('should handle zero hours', () => {
            const result = timeStringToMinutes('00:45');
            expect(result).toBe(45);
        });

        it('should handle zero minutes', () => {
            const result = timeStringToMinutes('05:00');
            expect(result).toBe(300);
        });

        it('should handle 24-hour time', () => {
            const result = timeStringToMinutes('24:00');
            expect(result).toBe(1440);
        });

        it('should convert midnight correctly', () => {
            const result = timeStringToMinutes('00:00');
            expect(result).toBe(0);
        });

        it('should handle times with leading zeros', () => {
            const result = timeStringToMinutes('09:05');
            expect(result).toBe(545);
        });
    });

    describe('isDateInPast', () => {
        it('should return true for past dates', () => {
            const pastDate = dayjs().subtract(1, 'day');
            expect(isDateInPast(pastDate)).toBe(true);
        });

        it('should return false for future dates', () => {
            const futureDate = dayjs().add(1, 'day');
            expect(isDateInPast(futureDate)).toBe(false);
        });

        it('should return false for today', () => {
            const today = dayjs();
            expect(isDateInPast(today)).toBe(false);
        });

        it('should return true for dates far in the past', () => {
            const farPastDate = dayjs().subtract(100, 'year');
            expect(isDateInPast(farPastDate)).toBe(true);
        });

        it('should return false for dates far in the future', () => {
            const farFutureDate = dayjs().add(100, 'year');
            expect(isDateInPast(farFutureDate)).toBe(false);
        });
    });

    describe('getDateValidationError', () => {
        it('should return null for valid date within range', () => {
            const result = getDateValidationError('2000-01-01', {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
            });
            expect(result).toBeNull();
        });

        it('should return null for empty value', () => {
            const result = getDateValidationError('', {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
            });
            expect(result).toBeNull();
        });

        it('should return error for date before earliest allowed', () => {
            const result = getDateValidationError('1940-01-01', {
                earliest: '1950-01-01',
                tooEarly: 'Date is too early',
            });
            expect(result).toBe('Date is too early');
        });

        it('should return error for future date when not allowed', () => {
            const tomorrow = dayjs().add(1, 'day').format('YYYY-MM-DD');
            const result = getDateValidationError(tomorrow, {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
                allowFuture: false,
                future: 'Cannot be in the future',
            });
            expect(result).toBe('Cannot be in the future');
        });

        it('should allow future date when allowFuture is true', () => {
            const tomorrow = dayjs().add(1, 'day').format('YYYY-MM-DD');
            const result = getDateValidationError(tomorrow, {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
                allowFuture: true,
            });
            expect(result).toBeNull();
        });

        it('should use default future error message', () => {
            const tomorrow = dayjs().add(1, 'day').format('YYYY-MM-DD');
            const result = getDateValidationError(tomorrow, {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
                allowFuture: false,
            });
            expect(result).toBe('Datum kann nicht in der Zukunft liegen');
        });

        it('should validate date at earliest boundary', () => {
            const result = getDateValidationError('1950-01-01', {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
            });
            expect(result).toBeNull();
        });

        it('should reject date one day before earliest', () => {
            const result = getDateValidationError('1949-12-31', {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
            });
            expect(result).toBe('Too early');
        });

        it('should handle today as valid date', () => {
            const today = dayjs().format('YYYY-MM-DD');
            const result = getDateValidationError(today, {
                earliest: '1950-01-01',
                tooEarly: 'Too early',
                allowFuture: false,
            });
            expect(result).toBeNull();
        });
    });
});
