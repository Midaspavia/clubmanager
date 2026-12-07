package ch.ssgn.clubmanager.backend.service;

import static ch.ssgn.clubmanager.backend.security.SecurityConfig.sha256;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Email;
import ch.ssgn.clubmanager.backend.entity.EmailChangeToken;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.repository.EmailChangeTokenRepository;
import ch.ssgn.clubmanager.backend.repository.MemberRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@ExtendWith(MockitoExtension.class)
class EmailChangeTokenServiceTest {

    @Mock
    private EmailChangeTokenRepository emailChangeTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private MemberRepository memberRepository;

    private EmailChangeTokenService emailChangeTokenService;
    private UserAccount userAccount;
    private Member member;

    @BeforeEach
    void setUp() {
        emailChangeTokenService =
                new EmailChangeTokenService(emailChangeTokenRepository, emailService, memberRepository);
        ReflectionTestUtils.setField(emailChangeTokenService, "emailChangeTokenExpirationTime", 600L);
        ReflectionTestUtils.setField(emailChangeTokenService, "frontendDomain", "http://localhost:5173");

        userAccount = new UserAccount("firstName@lastName.com");
        userAccount.generateId();
        member = new Member("Max", "Muster", "firstName@lastName.com");
    }

    @Test
    void testRequestEmailChange() {
        TransactionSynchronizationManager.initSynchronization();
        try {
            when(memberRepository.findByUserAccount(userAccount)).thenReturn(Optional.of(member));

            Email savedEmail = mock(Email.class);
            UUID emailId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
            when(savedEmail.getId()).thenReturn(emailId);
            when(emailService.createEmailChangeEmail(eq(member), anyString(), eq("new@email.com")))
                    .thenReturn(savedEmail);

            String newEmail = "new@email.com";
            emailChangeTokenService.requestEmailChange(userAccount, newEmail);

            List<TransactionSynchronization> syncs = TransactionSynchronizationManager.getSynchronizations();
            assertEquals(1, syncs.size());

            syncs.get(0).afterCommit();
            verify(emailService).sendEmail(emailId);
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
        }
    }

    @Test
    void testRequestEmailChangeMemberNotFound() {
        when(memberRepository.findByUserAccount(userAccount)).thenReturn(Optional.empty());

        String newEmail = "new@email.com";
        org.junit.jupiter.api.Assertions.assertThrows(
                RuntimeException.class, () -> emailChangeTokenService.requestEmailChange(userAccount, newEmail));

        verify(emailChangeTokenRepository).deleteByUser(userAccount);
        verify(emailService, never()).createEmailChangeEmail(any(), anyString(), anyString());
        verify(emailService, never()).sendEmail(any());
    }

    @Test
    void testValidateEmailChangeToken() {
        String rawToken = "valid-token";
        String tokenHash = sha256(rawToken);
        String newEmail = "new@email.com";
        EmailChangeToken emailChangeToken =
                new EmailChangeToken(userAccount, newEmail, Instant.now().plusSeconds(100), tokenHash);

        when(emailChangeTokenRepository.findByTokenHashAndExpiryDateAfter(eq(tokenHash), any(Instant.class)))
                .thenReturn(Optional.of(emailChangeToken));

        Optional<EmailChangeToken> result = emailChangeTokenService.validateEmailChangeToken(rawToken);

        assertTrue(result.isPresent(), "Email change token should be present for valid token");
        assertEquals(emailChangeToken, result.get());
        assertEquals(newEmail, result.get().getNewEmail());
    }

    @Test
    void testValidateEmailChangeTokenNotFound() {
        String rawToken = "missing-token";
        String tokenHash = sha256(rawToken);

        when(emailChangeTokenRepository.findByTokenHashAndExpiryDateAfter(eq(tokenHash), any(Instant.class)))
                .thenReturn(Optional.empty());

        Optional<EmailChangeToken> result = emailChangeTokenService.validateEmailChangeToken(rawToken);

        assertTrue(result.isEmpty(), "Result should be empty when token hash is not found");
    }
}
