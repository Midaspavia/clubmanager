package ch.ssgn.clubmanager.backend.service;

import static ch.ssgn.clubmanager.backend.security.SecurityConfig.getRawSecureToken;
import static ch.ssgn.clubmanager.backend.security.SecurityConfig.sha256;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.PasswordResetToken;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Service for handling password reset operations.
 */
@Service
@Transactional(readOnly = true)
public class PasswordResetTokenService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PasswordResetTokenService.class);
    private static final int TOKEN_LENGTH = 32;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final MemberRepository memberRepository;

    @Value("${app.security.password-reset-token-expiration-time}")
    private long passwordResetTokenExpirationTime;

    public PasswordResetTokenService(
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailService emailService,
            MemberRepository memberRepository) {
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.memberRepository = memberRepository;

        LOGGER.debug(
                "PasswordResetTokenService initialized with PasswordResetTokenRepository={} emailService={}"
                        + "messageSource={} templateEngine={} memberRepository={}",
                passwordResetTokenRepository,
                emailService,
                memberRepository);
    }

    /**
     * Creates a new password reset token for the given user account, saves it to the database,
     * and sends an email with the reset link.
     *
     * @param userAccount The user account for which the password reset token is being created.
     */
    @Transactional
    public void userPasswordReset(UserAccount userAccount) {
        LOGGER.info("Password reset requested for user: {}", userAccount.getEmail());
        passwordResetTokenRepository.deleteByUser(userAccount);

        Member member = memberRepository
                .findByUserAccount(userAccount)
                .orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND));

        String resetToken = createPasswordResetToken(userAccount, passwordResetTokenExpirationTime);

        Email passwordResetNotification = emailService.createPasswordResetEmail(member, resetToken);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.sendEmail(passwordResetNotification.getId());
            }
        });
    }

    /**
     * Creates a password resetToken for the given user account, saves it to the database, and returns raw token hash.
     * @param userAccount the account to create the password reset token
     * @return hashed password reset token
     */
    public String createPasswordResetToken(UserAccount userAccount, long expirationTime) {
        Instant expiration = Instant.now().plusSeconds(expirationTime);
        String rawToken = getRawSecureToken(TOKEN_LENGTH);
        String tokenHash = sha256(rawToken);

        PasswordResetToken pwResetToken = new PasswordResetToken(userAccount, expiration, tokenHash);
        passwordResetTokenRepository.save(pwResetToken);
        return rawToken;
    }

    /**
     * Validates the provided password reset token and returns the associated user account if it is valid.
     */
    public Optional<UserAccount> validatePasswordResetToken(String token) {
        String tokenHash = sha256(token);
        Optional<PasswordResetToken> pwResetToken =
                passwordResetTokenRepository.findByTokenHashAndExpiryDateAfter(tokenHash, Instant.now());
        if (pwResetToken.isEmpty()) {
            LOGGER.warn("Invalid or expired password reset token: {}", token);
            return Optional.empty();
        } else {
            LOGGER.info(
                    "Valid password reset token found for user: {}",
                    pwResetToken.get().getUser());
            return Optional.of(pwResetToken.get().getUser());
        }
    }
}
