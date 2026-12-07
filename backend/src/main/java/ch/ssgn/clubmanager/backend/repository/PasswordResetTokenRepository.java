package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.PasswordResetToken;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for the PasswordResetToken entity.
 */
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, String> {

    /**
     * Find a password reset token by its hash and expiry date.
     *
     * @param tokenHash the hash of the token
     * @param now       the current time
     * @return the password reset token if it exists and has not expired, otherwise an empty Optional
     */
    Optional<PasswordResetToken> findByTokenHashAndExpiryDateAfter(String tokenHash, Instant now);

    /**
     * Delete the password reset token associated with the given user.
     *
     * @param user the user account
     */
    void deleteByUser(UserAccount user);

    /**
     * Delete all password reset tokens that have expired.
     *
     * @param now the current time
     */
    void deleteByExpiryDateBefore(Instant now);
}
