package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

@Entity
@Table(name = "email")
public class Email {

    private static final Pattern EMAIL_PATTERN = Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    @Id
    private UUID id;

    @Column
    private String recipientEmailAddress;

    @ManyToOne
    @NotNull(message = "Sender must not be null")
    @JoinColumn(name = "sender_id")
    private Member sender;

    @Column(length = 64)
    @NotNull(message = "Subject must not be null")
    @NotBlank(message = "Subject must not be empty")
    private String subject;

    @Column(columnDefinition = "TEXT")
    @NotNull(message = "HTML Body must not be null")
    @NotBlank(message = "HTML Body must not be empty")
    private String htmlBody;

    @Column(columnDefinition = "TEXT")
    @NotNull(message = "MSG Body must not be null")
    @NotBlank(message = "MSG Body must not be empty")
    private String msgBody;

    @OneToMany(mappedBy = "email", cascade = CascadeType.ALL)
    private final List<EmailAttachment> attachments = new ArrayList<>();

    @Column
    private LocalDateTime sentDate;

    @Column
    private String errorMessage;

    // da die Klasse selbst Email heisst, muess es komplett importiert werden
    @jakarta.validation.constraints.Email(message = "ReplyTo must be a valid email address")
    @Column
    private String replyTo;

    /**
     * Constructor for Email.
     *
     * @param recipient The recipient of the email
     * @param sender    The sender of the email
     * @param subject   The subject of the email
     * @param htmlBody  The HTML body of the email
     * @param msgBody   The MSG body of the email
     */
    public Email(Member recipient, Member sender, String subject, String htmlBody, String msgBody, String replyTo) {
        if (recipient == null || recipient.getEmail() == null) {
            throw new ApiException(ErrorCode.EMAIL_RECIPIENTS_NULL);
        }
        if (sender == null) {
            throw new ApiException(ErrorCode.EMAIL_SENDER_NULL);
        }
        if (subject == null || subject.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_SUBJECT_NULL);
        }
        if (htmlBody == null || htmlBody.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_BODY_NULL);
        }
        if (msgBody == null || msgBody.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_BODY_NULL);
        }
        if (replyTo != null && replyTo.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_REPLYTO_NULL);
        }
        this.recipientEmailAddress = recipient.getEmail();
        this.sender = sender;
        this.subject = subject;
        this.htmlBody = htmlBody;
        this.msgBody = msgBody;
        this.replyTo = replyTo;
    }

    /**
     * Constructor for Email.
     *
     * @param recipientEmailAddress The email address of the recipient
     * @param sender    The sender of the email
     * @param subject   The subject of the email
     * @param htmlBody  The HTML body of the email
     * @param msgBody   The MSG body of the email
     */
    public Email(
            String recipientEmailAddress,
            Member sender,
            String subject,
            String htmlBody,
            String msgBody,
            String replyTo) {
        if (recipientEmailAddress == null) {
            throw new ApiException(ErrorCode.EMAIL_RECIPIENTS_NULL);
        }
        if (!EMAIL_PATTERN.matcher(recipientEmailAddress).matches()) {
            throw new ApiException(ErrorCode.EMAIL_INVALID);
        }
        if (sender == null) {
            throw new ApiException(ErrorCode.EMAIL_SENDER_NULL);
        }
        if (subject == null || subject.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_SUBJECT_NULL);
        }
        if (htmlBody == null || htmlBody.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_BODY_NULL);
        }
        if (msgBody == null || msgBody.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_BODY_NULL);
        }
        if (replyTo != null && replyTo.isEmpty()) {
            throw new ApiException(ErrorCode.EMAIL_REPLYTO_NULL);
        }
        this.recipientEmailAddress = recipientEmailAddress;
        this.sender = sender;
        this.subject = subject;
        this.htmlBody = htmlBody;
        this.msgBody = msgBody;
        this.replyTo = replyTo;
    }

    /**
     * Required by JPA
     */
    protected Email() {}

    /**
     * Generates a UUID for the Email.
     */
    @PrePersist
    private void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    /**
     * Getter for the ID of the Email.
     *
     * @return The ID of the Email
     */
    public UUID getId() {
        return id;
    }

    /**
     * Getter for the sender of the email.
     *
     * @return The sender of the email
     */
    public Member getSender() {
        return sender;
    }

    /**
     * Getter for the subject of the email.
     *
     * @return The subject of the email
     */
    public String getSubject() {
        return subject;
    }

    /**
     * Getter for the HTML body of the email.
     *
     * @return The HTML body of the email
     */
    public String getHtmlBody() {
        return htmlBody;
    }

    /**
     * Getter for the MSG body of the email.
     *
     * @return The MSG body of the email
     */
    public String getMsgBody() {
        return msgBody;
    }

    /**
     * Getter for the attachments of the email.
     *
     * @return The attachments of the email
     */
    public List<EmailAttachment> getAttachments() {
        return List.copyOf(attachments);
    }

    /**
     * Setter for the sent-date of the email.
     */
    public void setSentDate() {
        this.sentDate = LocalDateTime.now();
    }

    /**
     * Getter for the sent-date of the email.
     *
     * @return The sent-date of the email
     */
    public LocalDateTime getSentDate() {
        return sentDate;
    }

    /**
     * Setter for the error message of the email.
     *
     * @param errorMessage The error message of the email
     */
    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    /**
     * Getter for the error message of the email.
     *
     * @return The error message of the email
     */
    public String getErrorMessage() {
        return errorMessage;
    }

    /**
     * Getter for the replyTo of the email.
     * @return The replyTo of the email
     */
    public String getReplyTo() {
        return replyTo;
    }

    /**
     * Getter for the recipientEmailAddress of the email.
     * @return The recipientEmailAddress of the email
     */
    public String getRecipientEmailAddress() {
        return recipientEmailAddress;
    }
}
