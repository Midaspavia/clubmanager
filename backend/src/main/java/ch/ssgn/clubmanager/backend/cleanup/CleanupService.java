package ch.ssgn.clubmanager.backend.cleanup;

import static java.time.OffsetDateTime.now;

import ch.ssgn.clubmanager.backend.repository.EmailChangeTokenRepository;
import ch.ssgn.clubmanager.backend.repository.FailedLoginRepository;
import ch.ssgn.clubmanager.backend.repository.JWTRefreshTokenRepository;
import ch.ssgn.clubmanager.backend.repository.LogRepository;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import jakarta.transaction.Transactional;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Service to Cleanup DB.
 */
@Service
public class CleanupService {

    private static final Logger LOGGER = LoggerFactory.getLogger(CleanupService.class);

    private final FailedLoginRepository failedLoginRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailChangeTokenRepository emailChangeTokenRepository;
    private final JWTRefreshTokenRepository jwtRefreshTokenRepository;
    private final LogRepository logRepository;

    @Value("${app.logging.retention.days}")
    private int logRetentionDays;

    /**
     * Constructor of CleanupService
     *
     * @param failedLoginRepository        the repository for accessing FailedLogin entities
     * @param passwordResetTokenRepository the repository for accessing PasswordResetToken entities
     * @param emailChangeTokenRepository   the repository for accessing EmailChangeToken entities
     * @param jwtRefreshTokenRepository    the repository for accessing JWTRefreshToken entities
     * @param logRepository               the repository for accessing Log entities
     */
    public CleanupService(
            FailedLoginRepository failedLoginRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailChangeTokenRepository emailChangeTokenRepository,
            JWTRefreshTokenRepository jwtRefreshTokenRepository,
            LogRepository logRepository) {
        this.failedLoginRepository = failedLoginRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailChangeTokenRepository = emailChangeTokenRepository;
        this.jwtRefreshTokenRepository = jwtRefreshTokenRepository;
        this.logRepository = logRepository;
    }

    /**
     * Scheduled method that performs cleanup of expired tokens and old failed login attempts.
     */
    @Scheduled(cron = "${app.cleanup.schedule}")
    @Transactional
    public void cleanup() {
        Instant now = Instant.now();

        LOGGER.debug("Running cleanup job");

        // failed logins (older than 24h)
        failedLoginRepository.deleteByTimestampBefore(now.minus(Duration.ofHours(24)));

        // password reset tokens (expired)
        passwordResetTokenRepository.deleteByExpiryDateBefore(now);

        // email change tokens (expired)
        emailChangeTokenRepository.deleteByExpiryDateBefore(now);

        // refresh tokens
        jwtRefreshTokenRepository.deleteByRevokedTrue();
        jwtRefreshTokenRepository.deleteByExpiryDateBefore(now);
    }

    /**
     * Scheduled method that deletes log entries older than 30 days.
     */
    @Transactional
    @Scheduled(cron = "${app.cleanup.schedule}")
    public void deleteOldLogs() {
        LOGGER.info("Starting log cleanup task. Retention period: {} days", logRetentionDays);

        // Delete logs older than the specified retention period
        logRepository.deleteByTimestampBefore(now().minusDays(logRetentionDays));
    }
}
