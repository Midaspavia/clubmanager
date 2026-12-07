package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.EmailChangeToken;
import ch.ssgn.clubmanager.backend.entity.JWTRefreshToken;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.SecurityConfig;
import java.time.Instant;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Service for authentication logic.
 */
@Service
@Transactional(readOnly = true)
public class UserAccountService {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserAccountService.class);
    private final UserAccountRepository userRepository;
    private final JWTTokenService jwtTokenService;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenService passwordResetTokenService;
    private final FailedLoginService failedLoginService;
    private final EmailService emailService;
    private final MemberRepository memberRepository;

    /**
     * Constructs a new instance of the UserAccountService.
     *
     * @param userRepository  the repository responsible for interacting with user account data
     * @param jwtTokenService the service responsible for handling JWT token generation and validation
     */
    public UserAccountService(
            UserAccountRepository userRepository,
            JWTTokenService jwtTokenService,
            FailedLoginService failedLoginService,
            PasswordEncoder passwordEncoder,
            PasswordResetTokenService passwordResetTokenService,
            EmailService emailService,
            MemberRepository memberRepository) {
        this.userRepository = userRepository;
        this.jwtTokenService = jwtTokenService;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetTokenService = passwordResetTokenService;
        this.failedLoginService = failedLoginService;
        this.emailService = emailService;
        this.memberRepository = memberRepository;
    }

    /**
     * Validates the given password against the stored password for the specified user account.
     *
     * @param user     the user account whose password is being validated
     * @param password the password provided for validation
     * @return true if the provided password matches the stored password for the user; false otherwise
     */
    private boolean isPasswordValid(UserAccount user, String password) {
        return passwordEncoder.matches(password, user.getPasswordHash());
    }

    /**
     * Authenticates a user based on the provided email and password, and returns a pair of tokens
     * if the authentication succeeds.
     *
     * @param email    the email address of the user attempting to log in
     * @param password the password associated with the provided email
     * @return an {@code Optional} containing a {@code TokenPair} if authentication is successful;
     * otherwise, an empty {@code Optional}
     */
    @Transactional
    public Optional<TokenPair> login(String email, String password, String ipAddress) {
        if (failedLoginService.isIpAddressLocked(ipAddress)) {
            LOGGER.warn("Login request blocked IP: {}", ipAddress);
            throw new ApiException(ErrorCode.TOO_MANY_REQUESTS);
        }
        Optional<UserAccount> userOpt = userRepository.findByEmail(email);
        if (userOpt.isEmpty()) {
            failedLoginService.addFailedLoginAttempt(null, ipAddress);
            LOGGER.info("Failed login attempt for email: {}", email);
            return Optional.empty();
        }
        UserAccount account = userOpt.get();
        if (failedLoginService.isUserAccountLocked(account)) {
            LOGGER.warn("Login request blocked: {} IP: {}", email, ipAddress);
            throw new ApiException(ErrorCode.TOO_MANY_REQUESTS);
        }
        if (!isPasswordValid(account, password)) {
            failedLoginService.addFailedLoginAttempt(account, ipAddress);
            LOGGER.info("Failed login attempt for account: {}", account.getEmail());
            return Optional.empty();
        }
        LOGGER.info("Successful login for email: {}", email);
        return Optional.of(new TokenPair(
                jwtTokenService.generateAccessToken(account), jwtTokenService.generateRefreshToken(account)));
    }

    /**
     * Logs out the user by revoking the associated refresh token.
     *
     * @param refreshToken the refresh token to be revoked, used to identify and terminate the user's session
     */
    @Transactional
    public void logout(String refreshToken) {
        jwtTokenService.revokeRefreshToken(refreshToken);
        LOGGER.info("JWTRefreshToken revoked: {}", refreshToken);
    }

    /**
     * Refreshes the token pair by validating the provided refresh token and generating a new access token if valid.
     *
     * @param refreshToken the refresh token to be validated and used to generate a new access token
     * @return an Optional containing a new TokenPair if the refresh token is valid, not revoked, and not expired;
     * otherwise, an empty Optional
     */
    @Transactional
    public Optional<TokenPair> refresh(String refreshToken) {
        LOGGER.debug("Refreshing JWTRefreshToken: {}", refreshToken);
        return jwtTokenService
                .getRefreshToken(refreshToken)
                .filter(jwtrt -> !jwtrt.isRevoked())
                .filter(jwtrt -> jwtrt.getExpiryDate().isAfter(Instant.now()))
                .map((JWTRefreshToken jwtrt) -> {
                    UserAccount user = jwtrt.getUser();
                    jwtTokenService.revokeRefreshToken(refreshToken);
                    return new TokenPair(
                            jwtTokenService.generateAccessToken(user), jwtTokenService.generateRefreshToken(user));
                });
    }

    /**
     * Changes the password of the specified user account. Sends the user a confirmation email of the change.
     *
     * @param user        the user account for which the password is to be changed
     * @param newPassword the string containing the new password
     * @return true if the password change was successful; false otherwise
     */
    @Transactional
    public boolean changePassword(UserAccount user, String newPassword) {
        if (SecurityConfig.isSecurePassword(newPassword)) {
            user.setPasswordHash(passwordEncoder.encode(newPassword));
            userRepository.save(user);
            Optional<Member> memberOpt = memberRepository.findByUserAccount(user);
            if (memberOpt.isPresent()) {
                Member member = memberOpt.get();
                Email passwordResetNotification = emailService.createPasswordChangeEmail(member);
                if (TransactionSynchronizationManager.isSynchronizationActive()) {
                    TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            emailService.sendEmail(passwordResetNotification.getId());
                        }
                    });
                } else {
                    emailService.sendEmail(passwordResetNotification.getId());
                }
            }
            LOGGER.info("Password changed for user: {}", user.getId());
            return true;
        }
        LOGGER.info("Password change failed for user: {}", user.getId());
        return false;
    }

    /**
     * Initiates the password reset process for a user account based on the provided password reset request data.
     *
     * @param email the email of the user account for which the password reset is requested
     */
    @Transactional
    public void resetPassword(String email) {
        userRepository.findByEmail(email).ifPresent(passwordResetTokenService::userPasswordReset);
    }

    /**
     * Changes the email of a user account and associated member based on a validated email change token.
     * Sends a confirmation notification to both the old and the new email address after the change.
     *
     * @param emailChangeToken the validated email change token containing the new email
     */
    @Transactional
    public void changeEmail(EmailChangeToken emailChangeToken) {
        UserAccount user = emailChangeToken.getUser();
        String oldEmail = user.getEmail();
        String newEmail = emailChangeToken.getNewEmail();

        if (userRepository.existsByEmail(newEmail) || memberRepository.existsByEmail(newEmail)) {
            LOGGER.warn("Email change failed: email already in use: {}", newEmail);
            throw new ApiException(ErrorCode.EMAIL_ALREADY_IN_USE);
        }

        Member member = memberRepository.findByUserAccount(user).orElseThrow(() -> {
            LOGGER.warn("Email change failed: member not found for user: {}", user.getId());
            return new ApiException(ErrorCode.MEMBER_NOT_FOUND);
        });

        member.setEmail(newEmail);
        memberRepository.save(member);
        user.setEmail(newEmail);
        userRepository.save(user);

        Email oldEmailNotification =
                emailService.createEmailChangedNotificationEmail(oldEmail, member, oldEmail, newEmail);
        Email newEmailNotification =
                emailService.createEmailChangedNotificationEmail(newEmail, member, oldEmail, newEmail);

        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCommit() {
                emailService.sendEmail(oldEmailNotification.getId());
                emailService.sendEmail(newEmailNotification.getId());
            }
        });

        LOGGER.info("Email changed for user: {} from: {} to: {}", user.getId(), oldEmail, newEmail);
    }

    /**
     * Validates the password of a user account.
     *
     * @param user     the user account to validate the password for
     * @param password the password to validate
     * @return true if the password is valid; false otherwise
     */
    public boolean validatePassword(UserAccount user, String password) {
        return passwordEncoder.matches(password, user.getPasswordHash());
    }

    /**
     * A record that encapsulates a pair of tokens used for authentication.
     * Contains an access token for accessing secured resources and a refresh token
     * for obtaining new
     */
    public record TokenPair(String accessToken, String refreshToken) {}
}
