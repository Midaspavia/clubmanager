package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;

/**
 * EmailAttachment entity class for the database.
 */
@Entity
@Table(name = "email_attachment")
public class EmailAttachment {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "text/plain", // txt
            "text/calendar", // ics
            "application/msword", // doc
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document", // docx
            "application/vnd.ms-excel", // xls
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", // xlsx
            "application/vnd.ms-powerpoint", // ppt
            "application/vnd.openxmlformats-officedocument.presentationml.presentation", // pptx
            "application/pdf", // pdf
            "image/jpeg", // jpeg, jpg
            "image/png", // png
            "text/csv", // CSV
            "application/zip", // ZIP
            "application/x-zip-compressed" // ZIP, other browser
            );

    @Id
    private UUID id;

    @NotNull(message = "File name must not be empty")
    @NotBlank(message = "File name must not be empty")
    @Column
    private String fileName;

    @NotNull(message = "Content type must not be empty")
    @NotBlank(message = "Content type must not be empty")
    @Column
    private String contentType;

    @Lob
    @JdbcTypeCode(java.sql.Types.BINARY)
    @Column(columnDefinition = "bytea")
    private byte[] data;

    @ManyToOne
    @JoinColumn(name = "email_id")
    @NotNull(message = "Email must not be null")
    private Email email;

    /**
     * Required by JPA
     */
    protected EmailAttachment() {}

    /**
     * Default constructor for EmailAttachment.
     *
     * @param fileName    The name of the file
     * @param contentType The content type of the file
     * @param data        The data of the file
     * @param email       The email that the file is attached to
     */
    public EmailAttachment(String fileName, String contentType, byte[] data, Email email) {
        if (fileName == null || fileName.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_FILENAME_NULL);
        }
        if (contentType == null || contentType.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_CONTENTTYPE_NULL);
        }
        if (data == null || data.length == 0) {
            throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_DATA_NULL);
        }
        if (email == null) {
            throw new ApiException(ErrorCode.EMAIL_NULL);
        }
        if (!isAllowedContentType(contentType)) {
            throw new ApiException(ErrorCode.EMAIL_ATTACHMENT_CONTENTTYPE_INVALID);
        }
        this.fileName = fileName;
        this.contentType = contentType;
        this.data = data.clone();
        this.email = email;
    }

    /**
     * Generates a UUID for the EmailAttachment.
     */
    @PrePersist
    private void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    /**
     * Getter for the ID of the EmailAttachment.
     *
     * @return The ID of the EmailAttachment
     */
    public UUID getId() {
        return id;
    }

    /**
     * Getter for the file name.
     *
     * @return The file name
     */
    public String getFileName() {
        return fileName;
    }

    /**
     * Getter for the content type.
     *
     * @return The content type
     */
    public String getContentType() {
        return contentType;
    }

    /**
     * Getter for the data.
     *
     * @return The data
     */
    public byte[] getData() {
        return data == null ? null : data.clone();
    }

    /**
     * Deletes the data of the EmailAttachment.
     */
    public void deleteData() {
        this.data = null;
    }

    /**
     * Checks if the content type is allowed.
     *
     * @param contentType The content type of the file
     * @return The email
     */
    public static boolean isAllowedContentType(String contentType) {
        return ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase());
    }
}
