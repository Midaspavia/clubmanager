import { describe, it, expect } from 'vitest';
import type { AxiosError } from 'axios';
import {
    isAxiosError,
    getErrorMessage,
    isErrorStatus,
    isNetworkError,
    getBadRequestDetails,
    getConflictDetails,
    getNotFoundDetails,
} from '@/utils/errorHandler';
const notFount = 404
const errorCode = 500
const badRequestCode = 400
const unauthorizedCode = 401

describe('errorHandler', () => {
    describe('isAxiosError', () => {
        it('should return true for axios errors', () => {
            const error = {
                isAxiosError: true,
                response: { status: 400 },
            } as AxiosError;
            expect(isAxiosError(error)).toBe(true);
        });

        it('should return false for regular errors', () => {
            const error = new Error('Regular error');
            expect(isAxiosError(error)).toBe(false);
        });

        it('should return false for null', () => {
            expect(isAxiosError(null)).toBe(false);
        });

        it('should return false for undefined', () => {
            expect(isAxiosError(undefined)).toBe(false);
        });

        it('should return false for strings', () => {
            expect(isAxiosError('error')).toBe(false);
        });

        it('should return false for objects without isAxiosError property', () => {
            const error = { response: { status: 400 } };
            expect(isAxiosError(error)).toBe(false);
        });
    });

    describe('getErrorMessage', () => {
        it('should return "An unexpected error occurred" for null', () => {
            const result = getErrorMessage(null);
            expect(result).toBe('An unexpected error occurred');
        });

        it('should return "An unexpected error occurred" for undefined', () => {
            const result = getErrorMessage(undefined);
            expect(result).toBe('An unexpected error occurred');
        });

        it('should return message from Error object', () => {
            const error = new Error('Custom error message');
            const result = getErrorMessage(error);
            expect(result).toBe('Custom error message');
        });

        it('should return string error as is', () => {
            const result = getErrorMessage('String error');
            expect(result).toBe('String error');
        });

        it('should return default message for unknown type', () => {
            const result = getErrorMessage(123);
            expect(result).toBe('An unexpected error occurred');
        });

        it('should handle axios error with specific HTTP status message', () => {
            const error = {
                isAxiosError: true,
                response: { status: 400, data: {} },
                message: 'Request failed',
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toContain('Ungültige');
        });

        it('should handle axios error with message in response data', () => {
            const error = {
                isAxiosError: true,
                response: {
                    status: 500,
                    data: { message: 'Custom backend error' },
                },
                message: 'Request failed',
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toBe('Custom backend error');
        });

        it('should handle axios error with error field in response data', () => {
            const error = {
                isAxiosError: true,
                response: {
                    status: 500,
                    data: { error: 'Backend error' },
                },
                message: 'Request failed',
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toBe('Backend error');
        });

        it('should handle 401 unauthorized error', () => {
            const error = {
                isAxiosError: true,
                response: { status: 401, data: {} },
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toContain('angemeldet');
        });

        it('should handle 403 forbidden error', () => {
            const error = {
                isAxiosError: true,
                response: { status: 403, data: {} },
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toContain('Berechtigung');
        });

        it('should handle 404 not found error', () => {
            const error = {
                isAxiosError: true,
                response: { status: 404, data: {} },
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toContain('nicht gefunden');
        });

        it('should handle 409 conflict error', () => {
            const error = {
                isAxiosError: true,
                response: { status: 409, data: {} },
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toContain('Konflikt');
        });

        it('should handle 500 internal server error', () => {
            const error = {
                isAxiosError: true,
                response: { status: 500, data: {} },
            } as AxiosError;
            const result = getErrorMessage(error);
            expect(result).toContain('Interner Serverfehler');
        });
    });

    describe('isErrorStatus', () => {
        it('should return true for matching axios error status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 404 },
            } as AxiosError;
            expect(isErrorStatus(error, notFount)).toBe(true);
        });

        it('should return false for non-matching status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 404 },
            } as AxiosError;
            expect(isErrorStatus(error, errorCode)).toBe(false);
        });

        it('should return false for non-axios errors', () => {
            const error = new Error('Regular error');
            expect(isErrorStatus(error, notFount)).toBe(false);
        });

        it('should return false for null', () => {
            expect(isErrorStatus(null, notFount)).toBe(false);
        });

        it('should handle 400 status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 400 },
            } as AxiosError;
            expect(isErrorStatus(error, badRequestCode)).toBe(true);
        });

        it('should handle 401 status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 401 },
            } as AxiosError;
            expect(isErrorStatus(error, unauthorizedCode)).toBe(true);
        });
    });

    describe('isNetworkError', () => {
        it('should return true for axios error without response', () => {
            const error = {
                isAxiosError: true,
                response: undefined,
                message: 'Network Error',
            } as AxiosError;
            expect(isNetworkError(error)).toBe(true);
        });

        it('should return false for axios error with response', () => {
            const error = {
                isAxiosError: true,
                response: { status: 500, data: {} },
            } as AxiosError;
            expect(isNetworkError(error)).toBe(false);
        });

        it('should return false for regular errors', () => {
            const error = new Error('Regular error');
            expect(isNetworkError(error)).toBe(false);
        });

        it('should return false for null', () => {
            expect(isNetworkError(null)).toBe(false);
        });

        it('should return false for strings', () => {
            expect(isNetworkError('Network error occurred')).toBe(false);
        });
    });

    describe('getBadRequestDetails', () => {
        it('should return bad request details for 400 error', () => {
            const data = { code: 1000, message: 'Invalid input' };
            const error = {
                isAxiosError: true,
                response: { status: 400, data },
            } as AxiosError;
            const result = getBadRequestDetails(error);
            expect(result).toEqual(data);
        });

        it('should return null for non-400 status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 500, data: { message: 'Server error' } },
            } as AxiosError;
            const result = getBadRequestDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for non-axios errors', () => {
            const error = new Error('Regular error');
            const result = getBadRequestDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for errors without response', () => {
            const error = {
                isAxiosError: true,
                response: undefined,
            } as AxiosError;
            const result = getBadRequestDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for null', () => {
            const result = getBadRequestDetails(null);
            expect(result).toBeNull();
        });
    });

    describe('getConflictDetails', () => {
        it('should return conflict details for 409 error', () => {
            const data = { code: 2000, message: 'Resource conflict' };
            const error = {
                isAxiosError: true,
                response: { status: 409, data },
            } as AxiosError;
            const result = getConflictDetails(error);
            expect(result).toEqual(data);
        });

        it('should return null for non-409 status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 500, data: { message: 'Server error' } },
            } as AxiosError;
            const result = getConflictDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for non-axios errors', () => {
            const error = new Error('Regular error');
            const result = getConflictDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for null', () => {
            const result = getConflictDetails(null);
            expect(result).toBeNull();
        });
    });

    describe('getNotFoundDetails', () => {
        it('should return not found details for 404 error', () => {
            const data = { code: 3000, message: 'Resource not found' };
            const error = {
                isAxiosError: true,
                response: { status: 404, data },
            } as AxiosError;
            const result = getNotFoundDetails(error);
            expect(result).toEqual(data);
        });

        it('should return null for non-404 status', () => {
            const error = {
                isAxiosError: true,
                response: { status: 500, data: { message: 'Server error' } },
            } as AxiosError;
            const result = getNotFoundDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for non-axios errors', () => {
            const error = new Error('Regular error');
            const result = getNotFoundDetails(error);
            expect(result).toBeNull();
        });

        it('should return null for null', () => {
            const result = getNotFoundDetails(null);
            expect(result).toBeNull();
        });
    });
});
