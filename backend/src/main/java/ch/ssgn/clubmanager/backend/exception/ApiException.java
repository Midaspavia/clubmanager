package ch.ssgn.clubmanager.backend.exception;

/**
 * Exception representing an API error tied to a specific error code.
 *
 * <p>This runtime exception is used to handle application-specific error scenarios
 * where each error is mapped to a predefined {@link ErrorCode} enum instance.
 * The associated error code provides standardized details about the error,
 * including a descriptive message and relevant HTTP status code.
 */
public class ApiException extends RuntimeException {

    private final ErrorCode errorCode;

    /**
     * Constructs a new ApiException with the specified error code.
     *
     * @param errorCode the {@link ErrorCode} instance that provides the error details,
     *                  such as a message and associated HTTP status code
     */
    public ApiException(ErrorCode errorCode) {
        super(errorCode.message());
        this.errorCode = errorCode;
    }

    /**
     * Constructs a new ApiException with the specified error code and a formatted message.
     *
     * @param errorCode the {@link ErrorCode} instance that provides the error details,
     *                  such as a message and associated HTTP status code
     * @param formatInput the input string to be formatted into the error message, allowing for dynamic error details
     */
    public ApiException(ErrorCode errorCode, String formatInput) {
        super(errorCode.message().formatted(formatInput));
        this.errorCode = errorCode;
    }

    /**
     * Retrieves the error code associated with this exception.
     *
     * @return the {@link ErrorCode} instance representing the error details,
     *         such as the error message and associated HTTP status code
     */
    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
