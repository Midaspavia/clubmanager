package ch.ssgn.clubmanager.backend.exception;

import org.springframework.http.HttpStatus;

/**
 * Enum representing standard error codes used in the application.
 * <p>
 * Each error code consists of:
 * - A unique integer code.
 * - A descriptive error message.
 * - An HTTP status code associated with the error.
 * <p>
 * <p>
 * 1xxx for User Rights
 * 2xxx for Database Errors
 * 3xxx for Validation Errors
 * 4xxx for Service Errors
 * <p>
 * This enum provides a standardized way to represent errors throughout the application
 * and is frequently used in conjunction with exceptions.
 */
public enum ErrorCode {
    INVALID_CREDENTIALS(1001, "Invalid credentials", HttpStatus.UNAUTHORIZED),
    INVALID_PASSWORD_RESET_TOKEN(1002, "Invalid Password Reset Token", HttpStatus.UNAUTHORIZED),
    AUTHENTICATION_REQUIRED(1003, "Authentication required", HttpStatus.UNAUTHORIZED),
    INVALID_ACCESS_TOKEN(1004, "Invalid Access Token", HttpStatus.UNAUTHORIZED),
    NOT_TRAINER_OF_MEMBER(1005, "User is not a trainer of the member", HttpStatus.FORBIDDEN),
    NOT_TRAINER_OF_GROUP(1006, "User is not a trainer of the group", HttpStatus.FORBIDDEN),
    NOT_ORGANIZER_OF_EVENT(1007, "User is not an organizer of the event", HttpStatus.FORBIDDEN),
    TOO_MANY_REQUESTS(1008, "Too many requests", HttpStatus.TOO_MANY_REQUESTS),
    INSUFFICIENT_PERMISSIONS(
            1009, "UserAccount has insufficient permissions to perform this action", HttpStatus.FORBIDDEN),
    MEMBER_NOT_INVITED(1010, "Member is not invited to the event", HttpStatus.FORBIDDEN),
    INVALID_EMAIL_CHANGE_TOKEN(1011, "Invalid or expired email change token", HttpStatus.GONE),
    NO_USER_IN_SYSTEM(1012, "No user in system", HttpStatus.UNAUTHORIZED),

    USER_ACCOUNT_NOT_FOUND(2001, "User Account not found", HttpStatus.NOT_FOUND),
    MEMBER_NOT_FOUND(2002, "Member not found", HttpStatus.NOT_FOUND),
    GROUP_NOT_FOUND(2003, "Group not found", HttpStatus.NOT_FOUND),
    EVENT_NOT_FOUND(2004, "Event not found", HttpStatus.NOT_FOUND),
    MEMBERSHIP_NOT_FOUND(2005, "Membership not found", HttpStatus.NOT_FOUND),
    EVENT_PARTICIPATION_STATUS_UNKNOWN(2006, "Event participation status unknown", HttpStatus.NOT_FOUND),
    DEFAULT_GROUP_NOT_FOUND(2007, "Default group not found", HttpStatus.NOT_FOUND),

    MEMBER_DUPLICATE(2101, "Member already exists", HttpStatus.CONFLICT),
    GROUP_NAME_DUPLICATE(2102, "Group name already exists", HttpStatus.CONFLICT),
    EMAIL_ALREADY_IN_USE(2103, "Email address is already in use", HttpStatus.CONFLICT),
    GUARDIAN_CONFLICT(2104, "Member is guardian of member %s", HttpStatus.CONFLICT),
    ADMIN_ALREADY_CREATED(2105, "Admin already created", HttpStatus.CONFLICT),

    WEAK_PASSWORD(3001, "New Password not matching secure password criteria", HttpStatus.UNPROCESSABLE_CONTENT),

    EMAIL_DTO_NULL(3101, "EmailDTO cannot be null", HttpStatus.BAD_REQUEST),
    EMAIL_NULL(3102, "Email cannot be null", HttpStatus.BAD_REQUEST),
    EMAIL_RECIPIENTS_NULL(3103, "Email recipients cannot be empty", HttpStatus.BAD_REQUEST),
    EMAIL_SUBJECT_NULL(3104, "Email Subject cannot be empty", HttpStatus.BAD_REQUEST),
    EMAIL_BODY_NULL(3105, "Email Body cannot be empty", HttpStatus.BAD_REQUEST),
    EMAIL_REPLYTO_NULL(3106, "Email replyTo cannot be empty", HttpStatus.BAD_REQUEST),
    EMAIL_ATTACHMENT_FILENAME_NULL(3107, "Email Attachment filename cannot be empty", HttpStatus.BAD_REQUEST),
    EMAIL_ATTACHMENT_CONTENTTYPE_NULL(3108, "Email Attachment contenttype cannot be empty", HttpStatus.BAD_REQUEST),
    EMAIL_ATTACHMENT_CONTENTTYPE_INVALID(3109, "Email Attachment contenttype is invalid", HttpStatus.BAD_REQUEST),
    EMAIL_ATTACHMENT_SIZE_TOO_BIG(3110, "Email Attachment size too big", HttpStatus.BAD_REQUEST),
    EMAIL_SENDER_NULL(3111, "Email sender cannot be null", HttpStatus.BAD_REQUEST),
    EMAIL_ATTACHMENT_DATA_NULL(3112, "Attachment data cannot be null or empty", HttpStatus.BAD_REQUEST),

    GROUP_NAME_NULL(3201, "Group name cannot be empty", HttpStatus.BAD_REQUEST),
    GROUP_NAME_TOO_LONG(3202, "Group name is too long", HttpStatus.BAD_REQUEST),
    GROUP_DESCRIPTION_TOO_LONG(3203, "Group description is too long", HttpStatus.BAD_REQUEST),
    GROUP_SHORT_NAME_NULL(3204, "Group short name cannot be empty", HttpStatus.BAD_REQUEST),
    GROUP_SHORT_NAME_INVALID(
            3205, "Group short name is too long or contains invalid characters", HttpStatus.BAD_REQUEST),
    GROUP_COLOR_INVALID(3206, "Group color is invalid", HttpStatus.BAD_REQUEST),
    SOURCE_AND_TARGET_SAME(3207, "Source and target cannot be the same", HttpStatus.BAD_REQUEST),
    SOURCE_GROUP_NULL(3208, "Source group cannot be null", HttpStatus.BAD_REQUEST),
    GROUP_NULL(3209, "Group cannot be null", HttpStatus.BAD_REQUEST),

    EVENT_REGISTRATION_DEADLINE_PASSED(3301, "Event registration deadline has passed", HttpStatus.BAD_REQUEST),
    EVENT_DATE_FORMATTING(3302, "Event date is not in the correct format (YYYY-MM-DD)", HttpStatus.BAD_REQUEST),
    EVENT_TIME_FORMATTING(3303, "Event time is not in the correct format (HH:mm)", HttpStatus.BAD_REQUEST),
    EVENT_END_BEFORE_START(3304, "Event end date/time is before start date/time", HttpStatus.BAD_REQUEST),
    EVENT_DATE_PAST(3305, "Event date is in the past", HttpStatus.BAD_REQUEST),
    EVENT_NAME_NULL(3306, "Event name cannot be empty", HttpStatus.BAD_REQUEST),
    EVENT_DATE_NULL(3307, "Event date cannot be empty", HttpStatus.BAD_REQUEST),
    EVENT_TIME_NULL(3308, "Event time cannot be empty", HttpStatus.BAD_REQUEST),
    EVENT_ID_NULL(3309, "Event id cannot be null", HttpStatus.BAD_REQUEST),
    EVENT_SEARCH_REQUEST_NULL(3310, "Event search request cannot be null", HttpStatus.BAD_REQUEST),
    EVENT_NULL(3311, "Event cannot be null", HttpStatus.BAD_REQUEST),
    EVENT_PARTICIPATION_STATUS_NULL(3312, "Event participation status cannot be null", HttpStatus.BAD_REQUEST),

    MEMBER_NULL(3401, "Member cannot be null", HttpStatus.BAD_REQUEST),
    UUID_NULL(3402, "UUID cannot be null", HttpStatus.BAD_REQUEST),
    PAGE_NUMBER_NOT_POSITIVE(3403, "Page number cannot be negative or zero", HttpStatus.BAD_REQUEST),
    PAGE_SIZE_NOT_POSITIVE(3404, "Page size cannot be negative or zero", HttpStatus.BAD_REQUEST),
    FILE_MISSING(3405, "File is missing", HttpStatus.BAD_REQUEST),
    SEPARATOR_TOO_LONG(3406, "Separator is too long", HttpStatus.BAD_REQUEST),
    ROLE_UNCHANGED(3407, "Role has not changed", HttpStatus.BAD_REQUEST),
    COUNTRY_CODE_INVALID(
            3408, "Country code is invalid, use null or a valid ISO 3166-1 alpha-3 code", HttpStatus.BAD_REQUEST),
    PHONE_NUMBER_FORMAT(3409, "Phone number is not in the correct format", HttpStatus.BAD_REQUEST),
    GUARDIAN_SELF_ASSIGNMENT(3410, "Member cannot be assigned as guardian of themselves", HttpStatus.BAD_REQUEST),
    FIRST_NAME_NULL(3411, "First name cannot be empty", HttpStatus.BAD_REQUEST),
    LAST_NAME_NULL(3412, "Last name cannot be empty", HttpStatus.BAD_REQUEST),
    BIRTHDATE_FUTURE(3413, "Birth date cannot be in the future", HttpStatus.BAD_REQUEST),
    AHV_EMPTY(3414, "AHV cannot be empty", HttpStatus.BAD_REQUEST),
    AHV_INVALID(3415, "AHV is not in the correct format or checksum invalid", HttpStatus.BAD_REQUEST),
    EMAIL_INVALID(3416, "Email is not in the correct format", HttpStatus.BAD_REQUEST),
    STREET_EMPTY(3417, "Street cannot be empty", HttpStatus.BAD_REQUEST),
    CITY_EMPTY(3418, "City cannot be empty", HttpStatus.BAD_REQUEST),
    POSTCODE_EMPTY(3419, "Postcode cannot be empty", HttpStatus.BAD_REQUEST),
    LICENSE_NUMBER_EMPTY(3420, "License number cannot be empty", HttpStatus.BAD_REQUEST),
    ROLE_NULL(3421, "Role cannot be null", HttpStatus.BAD_REQUEST),

    EXPIRY_DATE_NULL(3501, "Expiry date cannot be null", HttpStatus.BAD_REQUEST),
    TOKEN_HASH_NULL(3502, "Token hash cannot be null", HttpStatus.BAD_REQUEST),
    USER_ACCOUNT_NULL(3503, "User account cannot be null", HttpStatus.BAD_REQUEST),

    IP_ADDRESS_NULL(3601, "User IP address cannot be null", HttpStatus.INTERNAL_SERVER_ERROR),

    TEMPLATE_RENDERING_EXCEPTION(4001, "Error rendering email template", HttpStatus.INTERNAL_SERVER_ERROR),
    ICS_FILE_CREATION_EXCEPTION(4002, "Error creating ICS file", HttpStatus.INTERNAL_SERVER_ERROR),
    CSV_FILE_CREATION_EXCEPTION(4003, "Error creating CSV file", HttpStatus.INTERNAL_SERVER_ERROR),
    CSV_FILE_READ_EXCEPTION(4004, "Error reading CSV file", HttpStatus.INTERNAL_SERVER_ERROR),
    NO_ALGORITHM_EXCEPTION(4005, "Hashing algorithm is not available", HttpStatus.INTERNAL_SERVER_ERROR);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    /**
     * Constructs an instance of the ErrorCode enum with the specified attributes.
     *
     * @param code       the unique integer code representing the error
     * @param message    the descriptive message associated with the error
     * @param httpStatus the HTTP status code associated with the error
     */
    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }

    /**
     * Returns the unique integer code representing the error.
     *
     * @return the error code as an integer
     */
    public int code() {
        return code;
    }

    /**
     * Returns the descriptive error message associated with the error code.
     *
     * @return the error message as a string
     */
    public String message() {
        return message;
    }

    /**
     * Returns the HTTP status code associated with the error.
     *
     * @return the HTTP status code
     */
    public HttpStatus httpStatus() {
        return httpStatus;
    }
}
