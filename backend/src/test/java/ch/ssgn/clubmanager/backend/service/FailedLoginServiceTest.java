package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.FailedLogin;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.repository.FailedLoginRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class FailedLoginServiceTest {

    @Mock
    private FailedLoginRepository failedLoginRepository;

    private FailedLoginService failedLoginService;
    private UserAccount userAccount;

    @BeforeEach
    void setUp() {
        failedLoginService = new FailedLoginService(failedLoginRepository);
        userAccount = new UserAccount("user@example.com");
    }

    @Test
    void addFailedLoginAttempt_savesFailedLoginWithUserAccount() {
        failedLoginService.addFailedLoginAttempt(userAccount, "127.0.0.1");

        ArgumentCaptor<FailedLogin> captor = ArgumentCaptor.forClass(FailedLogin.class);
        verify(failedLoginRepository).save(captor.capture());

        FailedLogin saved = captor.getValue();
        assertSame(userAccount, ReflectionTestUtils.getField(saved, "userAccount"));
    }

    @Test
    void addFailedLoginAttempt_throwsOnNullIpAddress() {
        assertThrows(ApiException.class, () -> failedLoginService.addFailedLoginAttempt(userAccount, null));
        verify(failedLoginRepository, never()).save(any(FailedLogin.class));
    }

    @Test
    void addFailedLoginAttempt_throwsOnBlankIpAddress() {
        assertThrows(ApiException.class, () -> failedLoginService.addFailedLoginAttempt(userAccount, "   "));
        verify(failedLoginRepository, never()).save(any(FailedLogin.class));
    }

    @Test
    void isLocked_returnsTrueWhenUserHits30MinuteThreshold() {
        stubUserCounts(5L, 0L, 0L);

        boolean locked = failedLoginService.isUserAccountLocked(userAccount);

        assertTrue(locked);
        verify(failedLoginRepository, never()).countByIpAddressAndTimestampAfter(any(String.class), any());
    }

    @Test
    void isLocked_returnsTrueWhenUserHits60MinuteThreshold() {
        stubUserCounts(0L, 7L, 0L);

        boolean locked = failedLoginService.isUserAccountLocked(userAccount);

        assertTrue(locked);
        verify(failedLoginRepository, never()).countByIpAddressAndTimestampAfter(any(String.class), any());
    }

    @Test
    void isLocked_returnsTrueWhenUserHits180MinuteThreshold() {
        stubUserCounts(0L, 0L, 10L);

        boolean locked = failedLoginService.isUserAccountLocked(userAccount);

        assertTrue(locked);
        verify(failedLoginRepository, never()).countByIpAddressAndTimestampAfter(any(String.class), any());
    }

    @Test
    void isLocked_returnsTrueWhenIpHits30MinuteThreshold() {
        stubIpCounts(7L, 0L, 0L);

        boolean locked = failedLoginService.isIpAddressLocked("127.0.0.1");

        assertTrue(locked);
    }

    @Test
    void isLocked_returnsTrueWhenIpHits60MinuteThreshold() {
        stubIpCounts(0L, 10L, 0L);

        boolean locked = failedLoginService.isIpAddressLocked("127.0.0.1");

        assertTrue(locked);
    }

    @Test
    void isLocked_returnsTrueWhenIpHits24HourThreshold() {
        stubIpCounts(0L, 0L, 20L);

        boolean locked = failedLoginService.isIpAddressLocked("127.0.0.1");

        assertTrue(locked);
    }

    @Test
    void isLocked_returnsFalseWhenUserAndIpAreBelowThresholds() {
        stubUserCounts(4L, 6L, 9L);
        stubIpCounts(6L, 9L, 19L);

        boolean locked = failedLoginService.isIpAddressLocked("127.0.0.1");
        assertFalse(locked);

        locked = failedLoginService.isUserAccountLocked(userAccount);
        assertFalse(locked);
    }

    @Test
    void isLocked_normalizesIpBeforeRepositoryQueries() {
        stubIpCounts(0L, 0L, 0L);

        failedLoginService.isIpAddressLocked(" 127.0.0.1 ");

        verify(failedLoginRepository, times(3)).countByIpAddressAndTimestampAfter(eq("127.0.0.1"), any());
    }

    @Test
    void isLocked_returnsOriginalIpWhenNormalizationFails() {
        stubIpCounts(0L, 0L, 0L);
        String invalidIp = " %%invalid%% ";

        boolean locked = failedLoginService.isIpAddressLocked(invalidIp);

        assertFalse(locked);
        verify(failedLoginRepository, times(3)).countByIpAddressAndTimestampAfter(eq(invalidIp), any());
    }

    private void stubUserCounts(long attempts30, long attempts60, long attempts180) {
        when(failedLoginRepository.countByUserAccountAndTimestampAfter(eq(userAccount), any()))
                .thenReturn(attempts30, attempts60, attempts180);
    }

    private void stubIpCounts(long attempts30, long attempts60, long attempts24h) {
        when(failedLoginRepository.countByIpAddressAndTimestampAfter(any(String.class), any()))
                .thenReturn(attempts30, attempts60, attempts24h);
    }
}
