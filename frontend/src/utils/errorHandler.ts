import {AxiosError} from "axios";
import type {BadRequestResponse, ConflictResponse, NotFoundResponse} from "@/api/model";
import {extractErrorCode, getTranslationForErrorCode} from "@/utils/errorTranslations.ts";

const UNEXPECTED_ERROR = "An unexpected error occurred";

const HTTP_STATUS = {
    BAD_REQUEST: 400,
    UNAUTHORIZED: 401,
    FORBIDDEN: 403,
    NOT_FOUND: 404,
    CONFLICT: 409,
    INTERNAL_SERVER_ERROR: 500,
} as const;

const HTTP_STATUS_MESSAGES: Record<number, string> = {
    [HTTP_STATUS.BAD_REQUEST]: "Ungültige Anfrage. Bitte überprüfe deine Eingaben.",
    [HTTP_STATUS.UNAUTHORIZED]: "Du bist nicht angemeldet. Bitte melde dich an.",
    [HTTP_STATUS.FORBIDDEN]: "Du hast keine Berechtigung, diese Aktion durchzuführen.",
    [HTTP_STATUS.NOT_FOUND]: "Die angeforderte Ressource wurde nicht gefunden.",
    [HTTP_STATUS.CONFLICT]: "Diese Aktion steht im Konflikt mit bestehenden Daten.",
    [HTTP_STATUS.INTERNAL_SERVER_ERROR]: "Interner Serverfehler. Bitte versuche es später erneut.",
};

/**
 * Type guard to check if an error is an AxiosError
 */
export function isAxiosError(error: unknown): error is AxiosError {
    return typeof error === "object" && error !== null && "isAxiosError" in error;
}

/**
 * Extract a user-friendly message from response data, checking common fields like 'message' or 'error'
 */
function extractDataMessage(data: object): string | null {
    if ("message" in data && typeof data.message === "string") {
        return data.message;
    }
    if ("error" in data && typeof data.error === "string") {
        return data.error;
    }
    return null;
}

/**
 * Extract a user-friendly error message from an AxiosError, prioritizing backend error codes and response messages
 */
function getAxiosErrorMessage(error: AxiosError): string {
    const data = error.response?.data;
    if (data && typeof data === "object") {
        // Check backend error code first (if present) for a more specific translation
        const code = extractErrorCode(data as { code: number | null });
        if (code !== null) {
            const translation = getTranslationForErrorCode(code);
            if (translation) {
                return translation;
            }
            if (HTTP_STATUS_MESSAGES[code]) {
                return HTTP_STATUS_MESSAGES[code];
            }
        }
        // Fallback to common message fields in the response data if no specific translation is found
        const message = extractDataMessage(data);
        if (message) {
            return message;
        }
    }
    const status = error.response?.status;
    return status && HTTP_STATUS_MESSAGES[status] ? HTTP_STATUS_MESSAGES[status] : error.message || UNEXPECTED_ERROR;
}

/**
 * Extract a user-friendly error message from an API error
 */
export function getErrorMessage(error: unknown): string {
    if (!error) {
        return UNEXPECTED_ERROR;
    }
    if (isAxiosError(error)) {
        return getAxiosErrorMessage(error);
    }
    if (error instanceof Error) {
        return error.message;
    }
    if (typeof error === "string") {
        return error;
    }
    return UNEXPECTED_ERROR;
}

/**
 * Check if an error is a specific HTTP status code
 */
export function isErrorStatus(error: unknown, status: number): boolean {
    return isAxiosError(error) && error.response?.status === status;
}

/**
 * Check if an error is a network error (no response from server)
 */
export function isNetworkError(error: unknown): boolean {
    return isAxiosError(error) && !error.response;
}

/**
 * Type-safe error data extraction for BadRequestResponse
 */
export function getBadRequestDetails(error: unknown): BadRequestResponse | null {
    if (isAxiosError(error) && error.response?.status === HTTP_STATUS.BAD_REQUEST) {
        return error.response.data as BadRequestResponse;
    }
    return null;
}

/**
 * Type-safe error data extraction for ConflictResponse
 */
export function getConflictDetails(error: unknown): ConflictResponse | null {
    if (isAxiosError(error) && error.response?.status === HTTP_STATUS.CONFLICT) {
        return error.response.data as ConflictResponse;
    }
    return null;
}

/**
 * Type-safe error data extraction for NotFoundResponse
 */
export function getNotFoundDetails(error: unknown): NotFoundResponse | null {
    if (isAxiosError(error) && error.response?.status === HTTP_STATUS.NOT_FOUND) {
        return error.response.data as NotFoundResponse;
    }
    return null;
}
