package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/**
 * Entity class representing an email change token.
 */
@Entity
@Table(name = "email_change_token")
public class EmailChangeToken {

    @Id
    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount user;

    @Column(name = "new_email", nullable = false)
    private String newEmail;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    /**
     * Default constructor for EmailChangeToken.
     */
    public EmailChangeToken() {}

    /**
     * Constructor for EmailChangeToken.
     *
     * @param user       the user account
     * @param newEmail   the new email address to change to
     * @param expiryDate the expiry date
     * @param tokenHash  the hashed token
     */
    public EmailChangeToken(UserAccount user, String newEmail, Instant expiryDate, String tokenHash) {
        if (user == null) {
            throw new ApiException(ErrorCode.USER_ACCOUNT_NULL);
        }
        if (newEmail == null || newEmail.isBlank()) {
            throw new ApiException(ErrorCode.EMAIL_NULL);
        }
        if (expiryDate == null) {
            throw new ApiException(ErrorCode.EXPIRY_DATE_NULL);
        }
        if (tokenHash == null) {
            throw new ApiException(ErrorCode.TOKEN_HASH_NULL);
        }
        this.user = user;
        this.newEmail = newEmail;
        this.expiryDate = expiryDate;
        this.tokenHash = tokenHash;
    }

    /**
     * Returns the user account associated with this email change token.
     *
     * @return The user account associated with this token.
     */
    public UserAccount getUser() {
        return user;
    }

    /**
     * Returns the new email address to change to.
     *
     * @return The new email address.
     */
    public String getNewEmail() {
        return newEmail;
    }

    /**
     * Returns the token hash of the email change token.
     *
     * @return The token hash.
     */
    public String getTokenHash() {
        return tokenHash;
    }
}
