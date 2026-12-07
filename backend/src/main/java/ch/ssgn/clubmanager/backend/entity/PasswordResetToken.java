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
 * Entity class representing a password reset token.
 */
@Entity
@Table(name = "password_reset_token")
public class PasswordResetToken {

    @Id
    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount user;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    /**
     * Default constructor for PasswordResetToken.
     */
    public PasswordResetToken() {}

    /**
     * Constructor for PasswordResetToken.
     *
     * @param user       the user account
     * @param expiryDate the expiry date
     */
    public PasswordResetToken(UserAccount user, Instant expiryDate, String tokenHash) {
        if (user == null) {
            throw new ApiException(ErrorCode.USER_ACCOUNT_NULL);
        }
        if (expiryDate == null) {
            throw new ApiException(ErrorCode.EXPIRY_DATE_NULL);
        }
        if (tokenHash == null) {
            throw new ApiException(ErrorCode.TOKEN_HASH_NULL);
        }
        this.user = user;
        this.expiryDate = expiryDate;
        this.tokenHash = tokenHash;
    }

    /**
     * Returns the user account associated with this password reset token.
     *
     * @return The user account associated with this token.
     */
    public UserAccount getUser() {
        return user;
    }

    /**
     * Returns the token hash of the password reset token.
     *
     * @return The token hash.
     */
    public String getTokenHash() {
        return tokenHash;
    }
}
