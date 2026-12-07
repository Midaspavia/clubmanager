package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.EmailChangeToken;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for the EmailChangeToken entity.
 */
public interface EmailChangeTokenRepository extends JpaRepository<EmailChangeToken, String> {

    /**
     * Find an email change token by its hash and expiry date.
     *
     * @param tokenHash the hash of the token
     * @param now       the current time
     * @return the email change token if it exists and has not expired, otherwise an empty Optional
     */
    Optional<EmailChangeToken> findByTokenHashAndExpiryDateAfter(String tokenHash, Instant now);

    /**
     * Delete the email change token associated with the given user.
     *
     * @param user the user account
     */
    void deleteByUser(UserAccount user);

    /**
     * Delete all email change tokens that have expired.
     *
     * @param now the current time
     */
    void deleteByExpiryDateBefore(Instant now);
}
