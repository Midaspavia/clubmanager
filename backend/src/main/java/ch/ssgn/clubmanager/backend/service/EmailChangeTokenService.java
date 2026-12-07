package ch.ssgn.clubmanager.backend.service;

import static ch.ssgn.clubmanager.backend.security.SecurityConfig.getRawSecureToken;
import static ch.ssgn.clubmanager.backend.security.SecurityConfig.sha256;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.EmailChangeToken;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.EmailChangeTokenRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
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
 * Service for handling email change operations.
 */
@Service
@Transactional(readOnly = true)
public class EmailChangeTokenService {

    private static final Logger LOGGER = LoggerFactory.getLogger(EmailChangeTokenService.class);
    private static final int TOKEN_LENGTH = 32;
    public static final String CONFIRMATION_URL = "/change-email?token=";
    private final EmailChangeTokenRepository emailChangeTokenRepository;
    private final EmailService emailService;
    private final MemberRepository memberRepository;

    @Value("${app.security.email-change-token-expiration-time}")
    private long emailChangeTokenExpirationTime;

    @Value("${app.info.domain}")
    private String frontendDomain;

    public EmailChangeTokenService(
            EmailChangeTokenRepository emailChangeTokenRepository,
            EmailService emailService,
            MemberRepository memberRepository) {
        this.emailChangeTokenRepository = emailChangeTokenRepository;
        this.emailService = emailService;
        this.memberRepository = memberRepository;

        LOGGER.debug(
                "EmailChangeTokenService initialized with EmailChangeTokenRepository={} emailService={}"
                        + " memberRepository={}",
                emailChangeTokenRepository,
                emailService,
                memberRepository);
    }

    /**
     * Creates a new email change token for the given user account and new email,
     * saves it to the database, and sends an email with the confirmation link
     * to the NEW email address.
     *
     * @param userAccount The user account for which the email change is being requested.
     * @param newEmail    The new email address to change to.
     */
    @Transactional
    public void requestEmailChange(UserAccount userAccount, String newEmail) {
        LOGGER.info("Email change requested for user: {} to new email: {}", userAccount.getEmail(), newEmail);
        emailChangeTokenRepository.deleteByUser(userAccount);

        Member member = memberRepository
                .findByUserAccount(userAccount)
                .orElseThrow(() -> new ApiException(ErrorCode.MEMBER_NOT_FOUND));

        Instant expiration = Instant.now().plusSeconds(emailChangeTokenExpirationTime);
        String rawToken = getRawSecureToken(TOKEN_LENGTH);
        String tokenHash = sha256(rawToken);

        EmailChangeToken emailChangeToken = new EmailChangeToken(userAccount, newEmail, expiration, tokenHash);
        emailChangeTokenRepository.save(emailChangeToken);

        String changeLink = frontendDomain + CONFIRMATION_URL + rawToken;
        Email saved = emailService.createEmailChangeEmail(member, changeLink, newEmail);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.sendEmail(saved.getId());
            }
        });
    }

    /**
     * Validates the provided email change token and returns the associated token entity if it is valid.
     *
     * @param token the raw token to validate
     * @return an Optional containing the EmailChangeToken if valid, otherwise empty
     */
    public Optional<EmailChangeToken> validateEmailChangeToken(String token) {
        String tokenHash = sha256(token);
        Optional<EmailChangeToken> emailChangeToken =
                emailChangeTokenRepository.findByTokenHashAndExpiryDateAfter(tokenHash, Instant.now());
        if (emailChangeToken.isEmpty()) {
            LOGGER.warn("Invalid or expired email change token: {}", token);
            return Optional.empty();
        } else {
            LOGGER.info(
                    "Valid email change token found for user: {}",
                    emailChangeToken.get().getUser());
            return Optional.of(emailChangeToken.get());
        }
    }
}
