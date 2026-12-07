package ch.ssgn.clubmanager.backend.controller.controlleradvice;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.model.ErrorDto;
import jakarta.validation.ConstraintViolationException;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authorization.AuthorizationDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Global exception handler for all REST controllers.
 *
 * <p>Intercepts exceptions thrown by any {@code @RestController} and maps them
 * to appropriate HTTP responses with structured {@link ErrorDto} bodies.</p>
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /**
     * Catch-all handler for any unhandled {@link Exception}, returning a 500 Internal Server Error response.
     *
     * @param ex the unhandled exception
     * @return a {@link ResponseEntity} with HTTP 500 and a generic {@link ErrorDto} body
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorDto> handleGeneric(Exception ex) {
        String message = String.format("Unhandled exception occurred: %s", ex.getMessage());
        LOGGER.error(message, ex);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new ErrorDto(HttpStatus.INTERNAL_SERVER_ERROR.value(), "Unexpected error"));
    }

    /**
     * Handles {@link MethodArgumentNotValidException} by returning a 400 Bad Request response.
     *
     * <p>All field validation errors are collected and concatenated into a single
     * comma-separated message of the form {@code "fieldName: errorMessage"}.</p>
     *
     * @param ex the exception containing the binding result with field errors
     * @return a {@link ResponseEntity} with HTTP 400 and an {@link ErrorDto} body
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> handleValidation(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .collect(Collectors.joining(", "));

        return ResponseEntity.badRequest().body(new ErrorDto(HttpStatus.BAD_REQUEST.value(), message));
    }

    /**
     * Handles {@link MethodArgumentTypeMismatchException} by returning a 400 Bad Request response.
     *
     * <p>The error message indicates the invalid value and the parameter name.</p>
     *
     * @param ex the exception containing the parameter name and invalid value
     * @return a {@link ResponseEntity} with HTTP 400 and an {@link ErrorDto} body
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorDto> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        String message = String.format("Invalid value '%s' for parameter '%s'", ex.getValue(), ex.getName());
        return ResponseEntity.badRequest().body(new ErrorDto(HttpStatus.BAD_REQUEST.value(), message));
    }

    /**
     * Handles {@link ConstraintViolationException} by returning a 400 Bad Request response.
     *
     * <p>Triggered when {@code @Min}, {@code @Max}, or other constraint annotations on
     * controller method parameters fail validation.</p>
     *
     * @param ex the exception containing constraint violation details
     * @return a {@link ResponseEntity} with HTTP 400 and an {@link ErrorDto} body
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorDto> handleConstraintViolation(ConstraintViolationException ex) {
        String message = ex.getConstraintViolations().stream()
                .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                .collect(Collectors.joining(", "));
        return ResponseEntity.badRequest().body(new ErrorDto(HttpStatus.BAD_REQUEST.value(), message));
    }

    /**
     * Handles {@link AuthorizationDeniedException} by returning a response with a 403 Forbidden status
     * and an {@link ErrorDto} containing the relevant error code and message.
     *
     * @param ex the {@link AuthorizationDeniedException} thrown when a user is denied access due to insufficient authorization
     * @return a {@link ResponseEntity} with HTTP 403 status and an {@link ErrorDto} body containing
     *         the error code and a "Forbidden" message
     */
    @ExceptionHandler(AuthorizationDeniedException.class)
    public ResponseEntity<ErrorDto> handleAuthorizationDenied(AuthorizationDeniedException ex) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(new ErrorDto(HttpStatus.FORBIDDEN.value(), "Forbidden"));
    }

    /**
     * Handles {@link ApiException} by returning a response with the appropriate HTTP status
     * and an {@link ErrorDto} containing the error code and message.
     *
     * @param ex the {@link ApiException} containing the error details, including the associated ErrorCode
     *           with the HTTP status, code, and message
     * @return a {@link ResponseEntity} with the corresponding HTTP status and an {@link ErrorDto}
     *         including the error code and descriptive message
     */
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorDto> handleApiException(ApiException ex) {
        return ResponseEntity.status(ex.getErrorCode().httpStatus())
                .body(new ErrorDto(ex.getErrorCode().code(), ex.getMessage()));
    }
}
