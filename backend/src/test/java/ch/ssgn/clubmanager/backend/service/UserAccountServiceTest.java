package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.EmailChangeToken;
import ch.ssgn.clubmanager.backend.entity.JWTRefreshToken;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
class UserAccountServiceTest {

    @Mock
    private UserAccountRepository userRepository;

    @Mock
    private JWTTokenService jwtTokenService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    @Mock
    private FailedLoginService failedLoginService;

    @Mock
    private EmailService emailService;

    @Mock
    private MemberRepository memberRepository;

    private UserAccountService userAccountService;
    private UserAccount userAccount;

    @BeforeEach
    void setUp() {
        userAccountService = new UserAccountService(
                userRepository,
                jwtTokenService,
                failedLoginService,
                passwordEncoder,
                passwordResetTokenService,
                emailService,
                memberRepository);
        userAccount = new UserAccount("firstName@lastName.com");
        userAccount.generateId();
    }

    /**
     * Verifies that login returns an access and refresh token pair when the user exists.
     */
    @Test
    void testLogin() {
        when(userRepository.findByEmail(userAccount.getEmail())).thenReturn(Optional.of(userAccount));
        when(jwtTokenService.generateAccessToken(userAccount)).thenReturn("access-token");
        when(jwtTokenService.generateRefreshToken(userAccount)).thenReturn("refresh-token");
        when(passwordEncoder.matches("StrongPassword123!", "encoded")).thenReturn(true);

        userAccount.setPasswordHash("encoded");
        Optional<UserAccountService.TokenPair> tokenPair =
                userAccountService.login(userAccount.getEmail(), "StrongPassword123!", "127.0.0.1");

        assertTrue(tokenPair.isPresent(), "TokenPair should be present");
        assertEquals("access-token", tokenPair.get().accessToken(), "Access token should be the expected value");
        assertEquals("refresh-token", tokenPair.get().refreshToken(), "Refresh token should be the expected value");
        verify(userRepository).findByEmail(userAccount.getEmail());
        verify(jwtTokenService).generateAccessToken(userAccount);
        verify(jwtTokenService).generateRefreshToken(userAccount);
    }

    /**
     * Verifies that login returns an empty optional when no user exists for the given email.
     */
    @Test
    void testLoginUserNotFound() {
        when(userRepository.findByEmail("unknown@lastName.com")).thenReturn(Optional.empty());

        Optional<UserAccountService.TokenPair> tokenPair =
                userAccountService.login("unknown@lastName.com", "password", "127.0.0.1");

        assertTrue(tokenPair.isEmpty(), "TokenPair should be empty");
        verify(userRepository).findByEmail("unknown@lastName.com");
        verify(failedLoginService).addFailedLoginAttempt(null, "127.0.0.1");
        verify(jwtTokenService, never()).generateAccessToken(userAccount);
        verify(jwtTokenService, never()).generateRefreshToken(userAccount);
    }

    /**
     * Verifies that failed login attempts for unknown users are recorded.
     */
    @Test
    void testFailedLoginRecordedForUnknownUser() {
        String ip = "127.0.0.2";
        when(userRepository.findByEmail("noone@nowhere.com")).thenReturn(Optional.empty());
        Optional<UserAccountService.TokenPair> tokenPair =
                userAccountService.login("noone@nowhere.com", "bad-password", ip);
        assertTrue(tokenPair.isEmpty(), "TokenPair should be empty for unknown user");
        verify(userRepository).findByEmail("noone@nowhere.com");
        verify(failedLoginService).addFailedLoginAttempt(null, ip);
        verify(jwtTokenService, never()).generateAccessToken(userAccount);
        verify(jwtTokenService, never()).generateRefreshToken(userAccount);
    }

    /**
     * Verifies that a locked account cannot log in and no tokens are generated.
     */
    @Test
    void testLoginBlockedWhenAccountLocked() {
        String ip = "10.0.0.1";

        when(failedLoginService.isIpAddressLocked(ip)).thenReturn(true);

        ApiException ex = assertThrows(
                ApiException.class, () -> userAccountService.login(userAccount.getEmail(), "password", ip));
        assertEquals(ErrorCode.TOO_MANY_REQUESTS, ex.getErrorCode(), "Expected TOO_MANY_REQUESTS error code");

        verify(failedLoginService).isIpAddressLocked(ip);
        verify(jwtTokenService, never()).generateAccessToken(userAccount);
        verify(jwtTokenService, never()).generateRefreshToken(userAccount);
        verify(failedLoginService, never()).addFailedLoginAttempt(userAccount, ip);
    }

    /**
     * Verifies that login returns empty when the password does not match.
     */
    @Test
    void testLoginWrongPassword() {
        when(userRepository.findByEmail(userAccount.getEmail())).thenReturn(Optional.of(userAccount));
        when(passwordEncoder.matches("WrongPassword123!", "encoded")).thenReturn(false);
        userAccount.setPasswordHash("encoded");

        Optional<UserAccountService.TokenPair> tokenPair =
                userAccountService.login(userAccount.getEmail(), "WrongPassword123!", "127.0.0.1");

        assertTrue(tokenPair.isEmpty(), "TokenPair should be empty for wrong password");
        verify(userRepository).findByEmail(userAccount.getEmail());
        verify(passwordEncoder).matches("WrongPassword123!", "encoded");
        verify(jwtTokenService, never()).generateAccessToken(userAccount);
        verify(jwtTokenService, never()).generateRefreshToken(userAccount);
    }

    /**
     * Verifies that logout delegates revocation of the refresh token to the token service.
     */
    @Test
    void testLogout() {
        String refreshToken = "refresh-token";

        userAccountService.logout(refreshToken);

        verify(jwtTokenService).revokeRefreshToken(refreshToken);
    }

    /**
     * Verifies that refresh returns a new token pair when a valid refresh token is provided.
     */
    @Test
    void testRefresh() {
        String refreshToken = "refresh-token";
        JWTRefreshToken jwtRefreshToken =
                new JWTRefreshToken(userAccount, Instant.now().plusSeconds(100));

        when(jwtTokenService.getRefreshToken(refreshToken)).thenReturn(Optional.of(jwtRefreshToken));
        when(jwtTokenService.generateAccessToken(userAccount)).thenReturn("new-access-token");

        Optional<UserAccountService.TokenPair> tokenPair = userAccountService.refresh(refreshToken);

        assertTrue(tokenPair.isPresent(), "TokenPair should be present");
        assertEquals("new-access-token", tokenPair.get().accessToken(), "Access token should be regenerated");
        verify(jwtTokenService).getRefreshToken(refreshToken);
        verify(jwtTokenService).generateAccessToken(userAccount);
    }

    /**
     * Verifies that refresh returns an empty optional when the refresh token does not exist.
     */
    @Test
    void testRefreshTokenNotFound() {
        String refreshToken = "missing-refresh-token";
        when(jwtTokenService.getRefreshToken(refreshToken)).thenReturn(Optional.empty());

        Optional<UserAccountService.TokenPair> tokenPair = userAccountService.refresh(refreshToken);

        assertTrue(tokenPair.isEmpty(), "TokenPair should be empty");
        verify(jwtTokenService).getRefreshToken(refreshToken);
    }

    /**
     * Verifies that refresh returns an empty optional when the stored refresh token is revoked.
     */
    @Test
    void testRefreshRevokedToken() {
        String refreshToken = "revoked-refresh-token";
        JWTRefreshToken jwtRefreshToken =
                new JWTRefreshToken(userAccount, Instant.now().plusSeconds(100));
        jwtRefreshToken.revoke();

        when(jwtTokenService.getRefreshToken(refreshToken)).thenReturn(Optional.of(jwtRefreshToken));

        Optional<UserAccountService.TokenPair> tokenPair = userAccountService.refresh(refreshToken);

        assertTrue(tokenPair.isEmpty(), "TokenPair should be empty");
        verify(jwtTokenService).getRefreshToken(refreshToken);
        verify(jwtTokenService, never()).generateAccessToken(userAccount);
    }

    /**
     * Verifies that refresh returns an empty optional when the stored refresh token is expired.
     */
    @Test
    void testRefreshExpiredToken() {
        String refreshToken = "expired-refresh-token";
        JWTRefreshToken jwtRefreshToken =
                new JWTRefreshToken(userAccount, Instant.now().minusSeconds(10));

        when(jwtTokenService.getRefreshToken(refreshToken)).thenReturn(Optional.of(jwtRefreshToken));

        Optional<UserAccountService.TokenPair> tokenPair = userAccountService.refresh(refreshToken);

        assertNotNull(tokenPair, "TokenPair Optional should not be null");
        assertTrue(tokenPair.isEmpty(), "TokenPair should be empty");
        verify(jwtTokenService).getRefreshToken(refreshToken);
        verify(jwtTokenService, never()).generateAccessToken(userAccount);
    }

    /**
     * Verifies that changePassword persists encoded password for secure inputs.
     */
    @Test
    void testChangePasswordSuccess() {
        String newPassword = "Aa1!validPass";

        Member member = new Member("Test", "User", "test@user.com");

        when(passwordEncoder.encode(newPassword)).thenReturn("encoded-new-password");
        when(memberRepository.findByUserAccount(userAccount))
                .thenReturn(Optional.of(member)); // covers both subject + plain

        Email email = new Email(member, member, "subject", "<html>ok</html>", "plain", null);
        when(emailService.createPasswordChangeEmail(any())).thenReturn(email);

        boolean changed = userAccountService.changePassword(userAccount, newPassword);

        assertTrue(changed);
        assertEquals("encoded-new-password", userAccount.getPasswordHash());

        verify(passwordEncoder).encode(newPassword);
        verify(userRepository).save(userAccount);
        verify(memberRepository).findByUserAccount(userAccount);
        verify(emailService).createPasswordChangeEmail(any());
    }

    /**
     * Verifies that changePassword rejects insecure inputs and does not persist.
     */
    @Test
    void testChangePasswordInsecurePassword() {
        String insecurePassword = "weak";

        boolean changed = userAccountService.changePassword(userAccount, insecurePassword);

        assertFalse(changed, "Password change should fail for insecure input");
        verify(passwordEncoder, never()).encode(insecurePassword);
        verify(userRepository, never()).save(userAccount);
    }

    /**
     * Verifies that changeEmail updates both user and member emails and sends
     * notification emails to both the old and new address after commit.
     */
    @Test
    void testChangeEmailSendsNotificationsToOldAndNewEmail() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            String oldEmail = "old@email.com";
            String newEmail = "new@email.com";

            userAccount = new UserAccount(oldEmail);
            userAccount.generateId();
            Member member = new Member("Test", "User", oldEmail);

            EmailChangeToken token = mock(EmailChangeToken.class);
            when(token.getUser()).thenReturn(userAccount);
            when(token.getNewEmail()).thenReturn(newEmail);
            when(memberRepository.findByUserAccount(userAccount)).thenReturn(Optional.of(member));
            when(userRepository.existsByEmail(newEmail)).thenReturn(false);
            when(memberRepository.existsByEmail(newEmail)).thenReturn(false);

            Email savedOldNotification = mock(Email.class);
            UUID oldId = UUID.randomUUID();
            when(savedOldNotification.getId()).thenReturn(oldId);
            Email savedNewNotification = mock(Email.class);
            UUID newId = UUID.randomUUID();
            when(savedNewNotification.getId()).thenReturn(newId);

            when(emailService.createEmailChangedNotificationEmail(eq(oldEmail), eq(member), eq(oldEmail), eq(newEmail)))
                    .thenReturn(savedOldNotification);
            when(emailService.createEmailChangedNotificationEmail(eq(newEmail), eq(member), eq(oldEmail), eq(newEmail)))
                    .thenReturn(savedNewNotification);

            userAccountService.changeEmail(token);

            assertEquals(newEmail, userAccount.getEmail());
            assertEquals(newEmail, member.getEmail());
            verify(memberRepository).save(member);
            verify(userRepository).save(userAccount);

            List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
            assertEquals(1, syncs.size());

            syncs.get(0).afterCommit();
            verify(emailService).sendEmail(oldId);
            verify(emailService).sendEmail(newId);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    /**
     * Verifies that changeEmail throws when the new email is already in use.
     */
    @Test
    void testChangeEmailThrowsWhenEmailAlreadyInUse() {
        String oldEmail = "old@email.com";
        String newEmail = "new@email.com";

        userAccount = new UserAccount(oldEmail);
        userAccount.generateId();

        EmailChangeToken token = mock(EmailChangeToken.class);
        when(token.getUser()).thenReturn(userAccount);
        when(token.getNewEmail()).thenReturn(newEmail);
        when(userRepository.existsByEmail(newEmail)).thenReturn(true);

        assertThrows(ApiException.class, () -> userAccountService.changeEmail(token));
        verify(emailService, never()).createEmailChangedNotificationEmail(any(), any(), any(), any());
        verify(emailService, never()).sendEmail(any());
    }

    /**
     * Verifies that changeEmail throws when member is not found.
     */
    @Test
    void testChangeEmailThrowsWhenMemberNotFound() {
        String oldEmail = "old@email.com";
        String newEmail = "new@email.com";

        userAccount = new UserAccount(oldEmail);
        userAccount.generateId();

        EmailChangeToken token = mock(EmailChangeToken.class);
        when(token.getUser()).thenReturn(userAccount);
        when(token.getNewEmail()).thenReturn(newEmail);
        when(memberRepository.findByUserAccount(userAccount)).thenReturn(Optional.empty());

        assertThrows(ApiException.class, () -> userAccountService.changeEmail(token));
        verify(emailService, never()).createEmailChangedNotificationEmail(any(), any(), any(), any());
        verify(emailService, never()).sendEmail(any());
    }

    /**
     * Verifies that resetPassword delegates to token service when user exists.
     */
    @Test
    void testResetPasswordUserFound() {
        when(userRepository.findByEmail(userAccount.getEmail())).thenReturn(Optional.of(userAccount));

        userAccountService.resetPassword(userAccount.getEmail());

        verify(userRepository).findByEmail(userAccount.getEmail());
        verify(passwordResetTokenService).userPasswordReset(userAccount);
    }

    /**
     * Verifies that resetPassword does nothing when no user exists for email.
     */
    @Test
    void testResetPasswordUserNotFound() {
        when(userRepository.findByEmail("missing@lastName.com")).thenReturn(Optional.empty());

        userAccountService.resetPassword("missing@lastName.com");

        verify(userRepository).findByEmail("missing@lastName.com");
        verify(passwordResetTokenService, never()).userPasswordReset(any(UserAccount.class));
    }

    /**
     * Verifies that validatePassword returns true when encoder matches.
     */
    @Test
    void testValidatePasswordTrue() {
        userAccount.setPasswordHash("encoded");
        when(passwordEncoder.matches("Aa1!validPass", "encoded")).thenReturn(true);

        boolean valid = userAccountService.validatePassword(userAccount, "Aa1!validPass");

        assertTrue(valid, "validatePassword should return true for matching password");
        verify(passwordEncoder).matches("Aa1!validPass", "encoded");
    }

    /**
     * Verifies that validatePassword returns false when encoder does not match.
     */
    @Test
    void testValidatePasswordFalse() {
        userAccount.setPasswordHash("encoded");
        when(passwordEncoder.matches("Aa1!invalidPass", "encoded")).thenReturn(false);

        boolean valid = userAccountService.validatePassword(userAccount, "Aa1!invalidPass");

        assertFalse(valid, "validatePassword should return false for non-matching password");
        verify(passwordEncoder).matches("Aa1!invalidPass", "encoded");
    }
}
