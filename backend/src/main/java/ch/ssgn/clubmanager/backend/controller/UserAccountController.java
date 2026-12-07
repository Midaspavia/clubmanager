package ch.ssgn.clubmanager.backend.controller;

import ch.ssgn.clubmanager.backend.api.AuthApi;
import ch.ssgn.clubmanager.backend.entity.EmailChangeToken;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.model.ChangePasswordWithOldPasswordDto;
import ch.ssgn.clubmanager.backend.model.ChangePasswordWithResetTokenDto;
import ch.ssgn.clubmanager.backend.model.ConfirmEmailChangeRequestDto;
import ch.ssgn.clubmanager.backend.model.FirstAdminRequestDto;
import ch.ssgn.clubmanager.backend.model.LoginRequestDto;
import ch.ssgn.clubmanager.backend.model.MemberDto;
import ch.ssgn.clubmanager.backend.model.PasswordResetRequestDto;
import ch.ssgn.clubmanager.backend.model.RefreshRequestDto;
import ch.ssgn.clubmanager.backend.model.RequestEmailChangeRequestDto;
import ch.ssgn.clubmanager.backend.model.TokenResponseDto;
import ch.ssgn.clubmanager.backend.repository.EmailChangeTokenRepository;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.AuthenticatedUserProvider;
import ch.ssgn.clubmanager.backend.service.EmailChangeTokenService;
import ch.ssgn.clubmanager.backend.service.MemberService;
import ch.ssgn.clubmanager.backend.service.PasswordResetTokenService;
import ch.ssgn.clubmanager.backend.service.UserAccountService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.transaction.Transactional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for authentication endpoints.
 */
@RestController
public class UserAccountController implements AuthApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(UserAccountController.class);
    private final UserAccountService userAccountService;
    private final MemberService memberService;
    private final UserAccountRepository userAccountRepository;
    private final PasswordResetTokenService passwordResetTokenService;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailChangeTokenService emailChangeTokenService;
    private final EmailChangeTokenRepository emailChangeTokenRepository;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    @Autowired
    private HttpServletRequest request;

    /**
     * Constructor for UserAccountController.
     *
     * @param userAccountService The service for user account operations.
     */
    public UserAccountController(
            UserAccountService userAccountService,
            MemberService memberService,
            UserAccountRepository userAccountRepository,
            PasswordResetTokenService passwordResetTokenService,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailChangeTokenService emailChangeTokenService,
            EmailChangeTokenRepository emailChangeTokenRepository,
            AuthenticatedUserProvider authenticatedUserProvider) {
        this.userAccountService = userAccountService;
        this.memberService = memberService;
        this.userAccountRepository = userAccountRepository;
        this.passwordResetTokenService = passwordResetTokenService;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailChangeTokenService = emailChangeTokenService;
        this.emailChangeTokenRepository = emailChangeTokenRepository;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * Retrieves the access and refresh tokens for the provided login request.
     *
     * @param loginRequestDto the request object containing user login credentials,
     *                        including email and password
     * @return a ResponseEntity object containing a TokenResponseDto with the access and
     * refresh tokens if authentication is successful, or a 401 status if authentication fails
     */
    @Override
    public ResponseEntity<TokenResponseDto> login(LoginRequestDto loginRequestDto) {
        LOGGER.info("POST /login/ called for user: {}", loginRequestDto.getEmail());
        if (userAccountRepository.count() == 0) {
            throw new ApiException(ErrorCode.NO_USER_IN_SYSTEM);
        }

        String ipAddress = extractIpAddress(request);
        return userAccountService
                .login(loginRequestDto.getEmail(), loginRequestDto.getPassword(), ipAddress)
                .map((UserAccountService.TokenPair pair) -> {
                    TokenResponseDto response = new TokenResponseDto();
                    response.setAccessToken(pair.accessToken());
                    response.setRefreshToken(pair.refreshToken());
                    return ResponseEntity.ok(response);
                })
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_CREDENTIALS));
    }

    /**
     * Checks if an admin account exists.
     * @return true if an admin account exists, false otherwise
     */
    @Override
    public ResponseEntity<Boolean> checkFirstAdminExists() {
        LOGGER.info("GET /first-admin/ called");
        return ResponseEntity.ok(userAccountRepository.existsByRole(Role.ADMIN));
    }

    /**
     * Creates the first admin account if no admin exists yet.
     *
     * @param request request containing member information and password for the initial admin
     * @return created admin member
     */
    @Override
    public ResponseEntity<MemberDto> createFirstAdmin(FirstAdminRequestDto request) {
        LOGGER.info(
                "POST /first-admin/ called for user: {}", request.getMember().getEmail());
        if (userAccountRepository.existsByRole(Role.ADMIN)) {
            throw new ApiException(ErrorCode.ADMIN_ALREADY_CREATED);
        }
        MemberDto createdMember = memberService.createFirstAdmin(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdMember);
    }

    /**
     * Refreshes the access and refresh tokens based on the provided refresh token.
     *
     * @param refreshRequestDto the request object containing the refresh token
     * @return a ResponseEntity containing the updated access and refresh tokens
     * or a 401 status if the refreshing process fails
     */
    @Override
    public ResponseEntity<TokenResponseDto> refresh(RefreshRequestDto refreshRequestDto) {
        LOGGER.info("POST /refresh/ called");
        return userAccountService
                .refresh(refreshRequestDto.getRefreshToken())
                .map((UserAccountService.TokenPair pair) -> {
                    TokenResponseDto response = new TokenResponseDto();
                    response.setAccessToken(pair.accessToken());
                    response.setRefreshToken(pair.refreshToken());
                    return ResponseEntity.ok(response);
                })
                .orElse(ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
    }

    /**
     * Logs out the user by invalidating the provided refresh token.
     *
     * @param refreshRequestDto the request object containing the refresh token to be invalidated
     * @return a ResponseEntity with no content indicating the success of the logout operation
     */
    @Override
    public ResponseEntity<Void> logout(RefreshRequestDto refreshRequestDto) {
        LOGGER.info("POST /logout/ called");
        userAccountService.logout(refreshRequestDto.getRefreshToken());
        return ResponseEntity.noContent().build();
    }

    /**
     * Changes a user's password using a password reset token.
     *
     * @param dto contains the reset token and new password
     * @return 200 OK if successful
     */
    @Transactional
    @Override
    public ResponseEntity<Void> changePasswordResetToken(ChangePasswordWithResetTokenDto dto) {
        String token = dto.getPasswordResetToken();
        LOGGER.info("POST /password/change/ called");
        UserAccount user = passwordResetTokenService
                .validatePasswordResetToken(token)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_PASSWORD_RESET_TOKEN));
        boolean changed = userAccountService.changePassword(user, dto.getNewPassword());
        if (!changed) {
            throw new ApiException(ErrorCode.WEAK_PASSWORD);
        }
        passwordResetTokenRepository.deleteByUser(user);
        LOGGER.info("PasswordResetToken for user {} deleted", user.getId());
        return ResponseEntity.ok().build();
    }

    /**
     * Changes a user's password using their current password.
     *
     * @param userId the ID of the user
     * @param dto    contains the old and new password
     * @return 204 NO_CONTENT if successful
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'MEMBER')")
    public ResponseEntity<Void> changePasswordOldPassword(UUID userId, ChangePasswordWithOldPasswordDto dto) {
        LOGGER.info("POST /password/change/{} called", userId);

        if (!authenticatedUserProvider.getCurrentUserAccount().getId().equals(userId)) {
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }

        UserAccount user = userAccountRepository
                .findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND));

        if (!userAccountService.validatePassword(user, dto.getOldPassword())) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS);
        }
        if (!userAccountService.changePassword(user, dto.getNewPassword())) {
            throw new ApiException(ErrorCode.WEAK_PASSWORD);
        }
        return ResponseEntity.noContent().build();
    }

    /**
     * Initiates a password reset for a user.
     *
     * @param passwordResetRequestDto contains the user's email
     * @return 204 NO_CONTENT after request is processed
     */
    @Override
    public ResponseEntity<Void> resetPassword(PasswordResetRequestDto passwordResetRequestDto) {
        LOGGER.info("POST /reset-password/ called with email: {}", passwordResetRequestDto.getEmail());
        String email = passwordResetRequestDto.getEmail();
        userAccountService.resetPassword(email);
        return ResponseEntity.noContent().build();
    }

    /**
     * Revokes the ability for a user to reset their password by clearing the stored password hash
     * and initiating the password reset process for the specified user account.
     *
     * @param id the unique identifier of the user account whose reset password functionality is to be revoked
     * @return a {@code ResponseEntity<Void>} indicating the operation succeeded with no content
     * @throws ApiException if the user account with the given {@code id} is not found
     */
    @PreAuthorize("hasAnyRole('ADMIN')")
    @Override
    public ResponseEntity<Void> revokeAndResetPassword(UUID id) {
        LOGGER.info("GET /password/reset/{} called", id);
        UserAccount userAccount = userAccountRepository
                .findById(id)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND));
        userAccount.setPasswordHash("");
        userAccountService.resetPassword(userAccount.getEmail());
        return ResponseEntity.noContent().build();
    }

    /**
     * Confirms an email change using the token from the confirmation email.
     *
     * @param dto contains the email change token
     * @return 204 NO_CONTENT if successful
     */
    @Transactional
    @Override
    public ResponseEntity<Void> confirmEmailChange(ConfirmEmailChangeRequestDto dto) {
        String token = dto.getEmailChangeToken();
        LOGGER.info("POST /email/change/confirm/ called with token: {}", token);
        EmailChangeToken emailChangeToken = emailChangeTokenService
                .validateEmailChangeToken(token)
                .orElseThrow(() -> new ApiException(ErrorCode.INVALID_EMAIL_CHANGE_TOKEN));
        userAccountService.changeEmail(emailChangeToken);
        emailChangeTokenRepository.deleteByUser(emailChangeToken.getUser());
        LOGGER.info(
                "EmailChangeToken for user {} deleted",
                emailChangeToken.getUser().getId());
        return ResponseEntity.noContent().build();
    }

    /**
     * Requests an email change for a user account.
     *
     * @param userId the ID of the user account to change email for
     * @param dto contains the new email address
     * @return 204 NO_CONTENT if successful
     */
    @Override
    @Transactional
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER', 'MEMBER')")
    public ResponseEntity<Void> requestEmailChange(UUID userId, RequestEmailChangeRequestDto dto) {
        LOGGER.info("POST /email/change/request/{} called with new email: {}", userId, dto.getNewEmail());

        if (!authenticatedUserProvider.getCurrentUserAccount().getId().equals(userId)) {
            throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
        }

        UserAccount user = userAccountRepository
                .findById(userId)
                .orElseThrow(() -> new ApiException(ErrorCode.USER_ACCOUNT_NOT_FOUND));

        emailChangeTokenService.requestEmailChange(user, dto.getNewEmail());
        LOGGER.info("Email change requested for user: {} to: {}", userId, dto.getNewEmail());
        return ResponseEntity.noContent().build();
    }

    /**
     * Extracts the client IP address from the incoming HTTP request.
     * Resolution order:
     * 1. X-Forwarded-For - set by proxies/load balancers; the first (leftmost) address in the comma-separated list is used
     * as it represents the origin client.
     * 2. X-Real-IP - single-value alternative set by some reverse proxies (e.g. Nginx).
     * 3. RemoteAddr - TCP-level fallback; may reflect a proxy rather than the true client.
     *
     * @param request the request
     * @return the ip address
     */
    private String extractIpAddress(HttpServletRequest request) {
        String header = request.getHeader("X-Forwarded-For");
        if (header != null && !header.isBlank()) {
            String[] ips = header.split(",");
            return ips[0].trim();
        }

        String fallback = request.getHeader("X-Real-IP");
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }

        return request.getRemoteAddr();
    }
}
