import {describe, it, expect} from "vitest";
import {AxiosError} from "axios";
import {
    isAxiosError,
    getErrorMessage,
    isErrorStatus,
    isNetworkError,
    getBadRequestDetails,
    getConflictDetails,
    getNotFoundDetails,
} from "@/utils/errorHandler";

const HTTP_STATUS = {
    BAD_REQUEST: 400,
    UNAUTHORIZED: 401,
    FORBIDDEN: 403,
    NOT_FOUND: 404,
    CONFLICT: 409,
    INTERNAL_SERVER_ERROR: 500,
    SERVICE_UNAVAILABLE: 503,
} as const;

function createAxiosError(status: number, data: object): AxiosError {
    return {
        isAxiosError: true,
        response: {status, data},
        message: "Request failed",
    } as unknown as AxiosError;
}

function createNetworkError(): AxiosError {
    return {
        isAxiosError: true,
        response: null,
        message: "Network Error",
    } as unknown as AxiosError;
}

describe("errorHandler", () => {

    describe("isAxiosError", () => {
        it("returns true for an AxiosError", () => {
            const error = createAxiosError(HTTP_STATUS.BAD_REQUEST, {});
            expect(isAxiosError(error)).toBe(true);
        });

        it("returns false for a standard Error", () => {
            expect(isAxiosError(new Error("test"))).toBe(false);
        });

        it("returns false for a string", () => {
            expect(isAxiosError("error")).toBe(false);
        });

        it("returns false for null", () => {
            expect(isAxiosError(null)).toBe(false);
        });
    });

    describe("getErrorMessage", () => {
        it("returns message from response data.message", () => {
            const error = createAxiosError(HTTP_STATUS.BAD_REQUEST, {message: "Ungültige Anfrage. Bitte überprüfe deine Eingaben."});
            expect(getErrorMessage(error)).toBe("Ungültige Anfrage. Bitte überprüfe deine Eingaben.");
        });

        it("returns error from response data.error", () => {
            const error = createAxiosError(HTTP_STATUS.CONFLICT, {error: "Diese Aktion steht im Konflikt mit bestehenden Daten."});
            expect(getErrorMessage(error)).toBe("Diese Aktion steht im Konflikt mit bestehenden Daten.");
        });

        it("returns HTTP status message for 400", () => {
            const error = createAxiosError(HTTP_STATUS.BAD_REQUEST, {});
            expect(getErrorMessage(error)).toBe("Ungültige Anfrage. Bitte überprüfe deine Eingaben.");
        });

        it("returns HTTP status message for 401", () => {
            const error = createAxiosError(HTTP_STATUS.UNAUTHORIZED, {});
            expect(getErrorMessage(error)).toBe("Du bist nicht angemeldet. Bitte melde dich an.");
        });

        it("returns HTTP status message for 403", () => {
            const error = createAxiosError(HTTP_STATUS.FORBIDDEN, {});
            expect(getErrorMessage(error)).toBe("Du hast keine Berechtigung, diese Aktion durchzuführen.");
        });

        it("returns HTTP status message for 404", () => {
            const error = createAxiosError(HTTP_STATUS.NOT_FOUND, {});
            expect(getErrorMessage(error)).toBe("Die angeforderte Ressource wurde nicht gefunden.");
        });

        it("returns HTTP status message for 409", () => {
            const error = createAxiosError(HTTP_STATUS.CONFLICT, {});
            expect(getErrorMessage(error)).toBe("Diese Aktion steht im Konflikt mit bestehenden Daten.");
        });

        it("returns HTTP status message for 500", () => {
            const error = createAxiosError(HTTP_STATUS.INTERNAL_SERVER_ERROR, {});
            expect(getErrorMessage(error)).toBe("Interner Serverfehler. Bitte versuche es später erneut.");
        });

        it("returns axios message for unknown status", () => {
            const error = createAxiosError(HTTP_STATUS.SERVICE_UNAVAILABLE, {});
            expect(getErrorMessage(error)).toBe("Request failed");
        });

        it("returns message for standard Error", () => {
            expect(getErrorMessage(new Error("Something went wrong"))).toBe("Something went wrong");
        });

        it("returns string error directly", () => {
            expect(getErrorMessage("plain error")).toBe("plain error");
        });

        it("returns unexpected error for null", () => {
            expect(getErrorMessage(null)).toBe("An unexpected error occurred");
        });

        it("returns unexpected error for unknown object", () => {
            expect(getErrorMessage({foo: "bar"})).toBe("An unexpected error occurred");
        });
    });

    describe("isErrorStatus", () => {
        it("returns true when status matches", () => {
            const error = createAxiosError(HTTP_STATUS.NOT_FOUND, {});
            expect(isErrorStatus(error, HTTP_STATUS.NOT_FOUND)).toBe(true);
        });

        it("returns false when status does not match", () => {
            const error = createAxiosError(HTTP_STATUS.NOT_FOUND, {});
            expect(isErrorStatus(error, HTTP_STATUS.INTERNAL_SERVER_ERROR)).toBe(false);
        });

        it("returns false for non-axios error", () => {
            expect(isErrorStatus(new Error("test"), HTTP_STATUS.NOT_FOUND)).toBe(false);
        });
    });

    describe("isNetworkError", () => {
        it("returns true for network error", () => {
            const error = createNetworkError();
            expect(isNetworkError(error)).toBe(true);
        });

        it("returns false for error with response", () => {
            const error = createAxiosError(HTTP_STATUS.INTERNAL_SERVER_ERROR, {});
            expect(isNetworkError(error)).toBe(false);
        });
    });

    describe("getBadRequestDetails", () => {
        it("returns data for 400 error", () => {
            const data = {message: "Validation failed", fields: ["email"]};
            const error = createAxiosError(HTTP_STATUS.BAD_REQUEST, data);
            expect(getBadRequestDetails(error)).toEqual(data);
        });

        it("returns null for non-400 error", () => {
            const error = createAxiosError(HTTP_STATUS.INTERNAL_SERVER_ERROR, {});
            expect(getBadRequestDetails(error)).toBeNull();
        });
    });

    describe("getConflictDetails", () => {
        it("returns data for 409 error", () => {
            const data = {error: "Already exists"};
            const error = createAxiosError(HTTP_STATUS.CONFLICT, data);
            expect(getConflictDetails(error)).toEqual(data);
        });

        it("returns null for non-409 error", () => {
            const error = createAxiosError(HTTP_STATUS.BAD_REQUEST, {});
            expect(getConflictDetails(error)).toBeNull();
        });
    });

    describe("getNotFoundDetails", () => {
        it("returns data for 404 error", () => {
            const data = {error: "Resource not found"};
            const error = createAxiosError(HTTP_STATUS.NOT_FOUND, data);
            expect(getNotFoundDetails(error)).toEqual(data);
        });

        it("returns null for non-404 error", () => {
            const error = createAxiosError(HTTP_STATUS.INTERNAL_SERVER_ERROR, {});
            expect(getNotFoundDetails(error)).toBeNull();
        });
    });
});
