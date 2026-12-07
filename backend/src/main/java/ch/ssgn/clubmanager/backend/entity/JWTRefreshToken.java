package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "jwt_refresh_token")
public class JWTRefreshToken {

    @Id
    private UUID id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_account_id", nullable = false)
    private UserAccount user;

    private boolean revoked;

    @Column(name = "expiry_date", nullable = false)
    private Instant expiryDate;

    /**
     * Default constructor for the JWTRefreshToken class.
     * Initializes a new instance of the JWTRefreshToken entity.
     */
    protected JWTRefreshToken() {}

    /**
     * Constructs a new JWTRefreshToken instance with the specified user and expiry date.
     * Initializes the revoked state to false.
     *
     * @param user The user associated with this JWT refresh token.
     * @param expiryDate The expiration date of this JWT refresh token.
     */
    public JWTRefreshToken(UserAccount user, Instant expiryDate) {
        if (user == null) {
            throw new ApiException(ErrorCode.USER_ACCOUNT_NULL);
        }
        if (expiryDate == null) {
            throw new ApiException(ErrorCode.EXPIRY_DATE_NULL);
        }
        this.user = user;
        this.expiryDate = expiryDate;
        this.revoked = false;
    }

    /**
     * Retrieves the expiration date of the JWT refresh token.
     *
     * @return The expiration date as an {@code Instant}.
     */
    public Instant getExpiryDate() {
        return expiryDate;
    }

    /**
     * Retrieves the user account associated with this JWT refresh token.
     *
     * @return The {@code UserAccount} entity linked to this token.
     */
    public UserAccount getUser() {
        return user;
    }

    /**
     * Revokes the JWT refresh token.
     */
    public void revoke() {
        this.revoked = true;
    }

    /**
     * Checks whether the JWT refresh token is revoked.
     *
     * @return {@code true} if the token has been revoked, otherwise {@code false}.
     */
    public boolean isRevoked() {
        return revoked;
    }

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
     * Retrieves the unique identifier (UUID) representing the JWT refresh token.
     *
     * @return The UUID associated with the JWT refresh token.
     */
    public UUID getId() {
        return id;
    }
}
