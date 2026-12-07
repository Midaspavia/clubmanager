package ch.ssgn.clubmanager.backend.service;

import static ch.ssgn.clubmanager.backend.security.SecurityConfig.sha256;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.PasswordResetToken;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class PasswordResetTokenServiceTest {

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private MemberRepository memberRepository;

    private PasswordResetTokenService passwordResetTokenService;
    private UserAccount userAccount;

    @BeforeEach
    void setUp() {
        passwordResetTokenService =
                new PasswordResetTokenService(passwordResetTokenRepository, emailService, memberRepository);
        ReflectionTestUtils.setField(passwordResetTokenService, "passwordResetTokenExpirationTime", 600L);

        userAccount = new UserAccount("firstName@lastName.com");
        userAccount.generateId();
    }

    @Test
    void testUserPasswordResetMemberNotFound() {
        when(memberRepository.findByUserAccount(userAccount)).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> passwordResetTokenService.userPasswordReset(userAccount));

        verify(passwordResetTokenRepository).deleteByUser(userAccount);
        verify(emailService, never()).saveEmail(any(Email.class));
        verify(emailService, never()).sendEmail(any());
    }

    @Test
    void testValidatePasswordResetToken() {
        String rawToken = "valid-token";
        String tokenHash = sha256(rawToken);
        PasswordResetToken passwordResetToken =
                new PasswordResetToken(userAccount, Instant.now().plusSeconds(100), tokenHash);

        when(passwordResetTokenRepository.findByTokenHashAndExpiryDateAfter(eq(tokenHash), any(Instant.class)))
                .thenReturn(Optional.of(passwordResetToken));

        Optional<UserAccount> result = passwordResetTokenService.validatePasswordResetToken(rawToken);

        assertTrue(result.isPresent(), "User account should be present for valid token");
        assertEquals(userAccount, result.get());
    }

    @Test
    void testValidatePasswordResetTokenNotFound() {
        String rawToken = "missing-token";
        String tokenHash = sha256(rawToken);

        when(passwordResetTokenRepository.findByTokenHashAndExpiryDateAfter(eq(tokenHash), any(Instant.class)))
                .thenReturn(Optional.empty());

        Optional<UserAccount> result = passwordResetTokenService.validatePasswordResetToken(rawToken);

        assertTrue(result.isEmpty(), "Result should be empty when token hash is not found");
    }

    @Test
    void testSha256DeterministicAndUrlSafe() {
        String hash1 = sha256("same-input");
        String hash2 = sha256("same-input");
        String hash3 = sha256("different-input");

        assertEquals(hash1, hash2, "SHA-256 hash must be deterministic");
        assertFalse(hash1.contains("="), "URL-safe Base64 hash should not contain padding");
        assertNotEquals(hash1, hash3, "Different input should produce different hash");
    }

    @Test
    void testSha256WrapsNoSuchAlgorithmExceptionInRuntimeException() {
        try (MockedStatic<MessageDigest> messageDigestMock = mockStatic(MessageDigest.class)) {
            NoSuchAlgorithmException noSuchAlgorithmException = new NoSuchAlgorithmException("missing-algorithm");
            messageDigestMock.when(() -> MessageDigest.getInstance("SHA-256")).thenThrow(noSuchAlgorithmException);

            ApiException ex = assertThrows(ApiException.class, () -> sha256("input"));

            assertEquals(
                    ErrorCode.NO_ALGORITHM_EXCEPTION, ex.getErrorCode(), "Expected NO_ALGORITHM_EXCEPTION error code");
        }
    }
}
