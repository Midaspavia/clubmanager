package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.JWTRefreshToken;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

/**
 * Repository for the JWTRefreshToken entity.
 */
@Repository
public interface JWTRefreshTokenRepository extends JpaRepository<JWTRefreshToken, UUID> {

    /**
     * Find a refresh token by its ID and not revoked.
     *
     * @param id the ID of the refresh token
     * @return the refresh token if it exists and is not revoked, otherwise an empty Optional
     */
    Optional<JWTRefreshToken> findByIdAndRevokedFalse(UUID id);

    /**
     * Delete all revoked refresh tokens.
     */
    void deleteByRevokedTrue();

    /**
     * Delete all refresh tokens that have expired.
     *
     * @param now the current time
     */
    void deleteByExpiryDateBefore(Instant now);
}
