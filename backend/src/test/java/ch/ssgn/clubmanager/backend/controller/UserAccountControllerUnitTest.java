package ch.ssgn.clubmanager.backend.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.model.ChangePasswordWithOldPasswordDto;
import ch.ssgn.clubmanager.backend.model.ChangePasswordWithResetTokenDto;
import ch.ssgn.clubmanager.backend.model.PasswordResetRequestDto;
import ch.ssgn.clubmanager.backend.model.RequestEmailChangeRequestDto;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import ch.ssgn.clubmanager.backend.repository.UserAccountRepository;
import ch.ssgn.clubmanager.backend.security.AuthenticatedUserProvider;
import ch.ssgn.clubmanager.backend.service.EmailChangeTokenService;
import ch.ssgn.clubmanager.backend.service.PasswordResetTokenService;
import ch.ssgn.clubmanager.backend.service.UserAccountService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;

@ExtendWith(MockitoExtension.class)
class UserAccountControllerUnitTest {

    @Mock
    private UserAccountRepository userAccountRepository;

    @Mock
    private PasswordResetTokenService passwordResetTokenService;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private UserAccountService userAccountService;

    @Mock
    private EmailChangeTokenService emailChangeTokenService;

    @Mock
    private AuthenticatedUserProvider authenticatedUserProvider;

    @InjectMocks
    private UserAccountController userAccountController;

    @Test
    void testChangePasswordResetToken() {
        UserAccount user = new UserAccount("firstName@lastName.com");
        ChangePasswordWithResetTokenDto dto = new ChangePasswordWithResetTokenDto();
        dto.setPasswordResetToken("valid-reset-token");
        dto.setNewPassword("Aa1!validPass");

        when(passwordResetTokenService.validatePasswordResetToken("valid-reset-token"))
                .thenReturn(Optional.of(user));
        when(userAccountService.changePassword(user, "Aa1!validPass")).thenReturn(true);

        ResponseEntity<Void> response = userAccountController.changePasswordResetToken(dto);

        assertEquals(HttpStatusCode.valueOf(200), response.getStatusCode());
        verify(passwordResetTokenService).validatePasswordResetToken("valid-reset-token");
        verify(userAccountService).changePassword(user, "Aa1!validPass");
        verify(passwordResetTokenRepository).deleteByUser(user);
    }

    @Test
    void testChangePasswordResetTokenUnauthorized() {
        ChangePasswordWithResetTokenDto dto = new ChangePasswordWithResetTokenDto();
        dto.setPasswordResetToken("invalid-reset-token");
        dto.setNewPassword("Aa1!validPass");

        when(passwordResetTokenService.validatePasswordResetToken("invalid-reset-token"))
                .thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> userAccountController.changePasswordResetToken(dto));
        assertEquals(ErrorCode.INVALID_PASSWORD_RESET_TOKEN, ex.getErrorCode());
    }

    @Test
    void testChangePasswordResetTokenUnprocessableEntity() {
        UserAccount user = new UserAccount("firstName@lastName.com");
        ChangePasswordWithResetTokenDto dto = new ChangePasswordWithResetTokenDto();
        dto.setPasswordResetToken("valid-reset-token");
        dto.setNewPassword("weak");

        when(passwordResetTokenService.validatePasswordResetToken("valid-reset-token"))
                .thenReturn(Optional.of(user));
        when(userAccountService.changePassword(user, "weak")).thenReturn(false);

        ApiException ex = assertThrows(ApiException.class, () -> userAccountController.changePasswordResetToken(dto));
        assertEquals(ErrorCode.WEAK_PASSWORD, ex.getErrorCode());
    }

    @Test
    void testChangePasswordOldPassword() {
        UUID userId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        UserAccount user = new UserAccount("firstName@lastName.com");
        user.setId(userId);

        ChangePasswordWithOldPasswordDto dto = new ChangePasswordWithOldPasswordDto();
        dto.setOldPassword("OldPass123!");
        dto.setNewPassword("Aa1!validPass");

        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userAccountService.validatePassword(user, "OldPass123!")).thenReturn(true);
        when(userAccountService.changePassword(user, "Aa1!validPass")).thenReturn(true);
        when(authenticatedUserProvider.getCurrentUserAccount()).thenReturn(user);

        ResponseEntity<Void> response = userAccountController.changePasswordOldPassword(userId, dto);

        assertEquals(HttpStatusCode.valueOf(204), response.getStatusCode());
        verify(userAccountRepository).findById(userId);
        verify(userAccountService).validatePassword(user, "OldPass123!");
        verify(userAccountService).changePassword(user, "Aa1!validPass");
    }

    @Test
    void testChangePasswordOldPasswordWrongOldPassword() {
        UUID userId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        UserAccount user = new UserAccount("firstName@lastName.com");
        user.setId(userId);

        ChangePasswordWithOldPasswordDto dto = new ChangePasswordWithOldPasswordDto();
        dto.setOldPassword("WrongOldPass123!");
        dto.setNewPassword("Aa1!validPass");

        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userAccountService.validatePassword(user, "WrongOldPass123!")).thenReturn(false);
        when(authenticatedUserProvider.getCurrentUserAccount()).thenReturn(user);

        ApiException ex =
                assertThrows(ApiException.class, () -> userAccountController.changePasswordOldPassword(userId, dto));

        assertEquals(ErrorCode.INVALID_CREDENTIALS, ex.getErrorCode());
        verify(userAccountService, never()).changePassword(any(), any());
    }

    @Test
    void testChangePasswordOldPasswordUnprocessableEntity() {
        UUID userId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        UserAccount user = new UserAccount("firstName@lastName.com");
        user.setId(userId);

        ChangePasswordWithOldPasswordDto dto = new ChangePasswordWithOldPasswordDto();
        dto.setOldPassword("OldPass123!");
        dto.setNewPassword("weak");

        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(user));
        when(userAccountService.validatePassword(user, "OldPass123!")).thenReturn(true);
        when(userAccountService.changePassword(user, "weak")).thenReturn(false);
        when(authenticatedUserProvider.getCurrentUserAccount()).thenReturn(user);

        ApiException ex =
                assertThrows(ApiException.class, () -> userAccountController.changePasswordOldPassword(userId, dto));

        assertEquals(ErrorCode.WEAK_PASSWORD, ex.getErrorCode());
    }

    @Test
    void testResetPassword() {
        PasswordResetRequestDto requestDto = new PasswordResetRequestDto();
        requestDto.setEmail("firstName@lastName.com");

        ResponseEntity<Void> response = userAccountController.resetPassword(requestDto);

        assertEquals(HttpStatusCode.valueOf(204), response.getStatusCode());
        assertNull(response.getBody());
        verify(userAccountService).resetPassword("firstName@lastName.com");
    }

    @Test
    void testRequestEmailChange_asMemberForOwnAccount() {
        UUID userId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        UserAccount user = new UserAccount("test@example.com");
        user.setId(userId);
        user.setRole(Role.MEMBER);

        RequestEmailChangeRequestDto dto = new RequestEmailChangeRequestDto();
        dto.setNewEmail("newemail@example.com");

        when(authenticatedUserProvider.getCurrentUserAccount()).thenReturn(user);
        when(userAccountRepository.findById(userId)).thenReturn(Optional.of(user));

        ResponseEntity<Void> response = userAccountController.requestEmailChange(userId, dto);

        assertEquals(HttpStatusCode.valueOf(204), response.getStatusCode());
        verify(emailChangeTokenService).requestEmailChange(user, "newemail@example.com");
    }

    @Test
    void testRequestEmailChange_asMemberForOtherAccount_throwsForbidden() {
        UUID ownUserId = UUID.fromString("019cec37-23c5-7576-bcb4-23733a57763f");
        UUID targetUserId = UUID.randomUUID();
        UserAccount user = new UserAccount("test@example.com");
        user.setId(ownUserId);
        user.setRole(Role.MEMBER);

        RequestEmailChangeRequestDto dto = new RequestEmailChangeRequestDto();
        dto.setNewEmail("newemail@example.com");

        when(authenticatedUserProvider.getCurrentUserAccount()).thenReturn(user);

        ApiException ex =
                assertThrows(ApiException.class, () -> userAccountController.requestEmailChange(targetUserId, dto));

        assertEquals(ErrorCode.INSUFFICIENT_PERMISSIONS, ex.getErrorCode());
        verify(emailChangeTokenService, never()).requestEmailChange(any(), any());
    }
}
