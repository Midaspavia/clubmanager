package ch.ssgn.clubmanager.backend.cleanup;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.entity.LogLevel;
import ch.ssgn.clubmanager.backend.repository.EmailChangeTokenRepository;
import ch.ssgn.clubmanager.backend.repository.FailedLoginRepository;
import ch.ssgn.clubmanager.backend.repository.JWTRefreshTokenRepository;
import ch.ssgn.clubmanager.backend.repository.LogRepository;
import ch.ssgn.clubmanager.backend.repository.PasswordResetTokenRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.scheduling.support.CronExpression;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.transaction.annotation.Transactional;

class CleanupServiceTest {

    @Nested
    @DataJpaTest
    @AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
    class DeleteOldLogsWithDatabaseTests {

        @Value("${app.logging.retention.days}")
        private int retentionDays;

        @Value("${app.cleanup.schedule}")
        private String cronExpression;

        @Autowired
        private LogRepository logRepository;

        @Autowired
        private FailedLoginRepository failedLoginRepository;

        @Autowired
        private EmailChangeTokenRepository emailChangeTokenRepository;

        @Autowired
        private PasswordResetTokenRepository passwordResetTokenRepository;

        @Autowired
        private JWTRefreshTokenRepository jwtRefreshTokenRepository;

        private CleanupService cleanupService;

        @BeforeEach
        void setUp() {
            cleanupService = new CleanupService(
                    failedLoginRepository,
                    passwordResetTokenRepository,
                    emailChangeTokenRepository,
                    jwtRefreshTokenRepository,
                    logRepository);
            ReflectionTestUtils.setField(cleanupService, "logRetentionDays", retentionDays);
            logRepository.deleteAll();
        }

        @Test
        @Transactional
        void testDeleteOldLogs_DeletesOldEntries() {
            LogEntry oldLog = new LogEntry();
            oldLog.setTimestamp(OffsetDateTime.now().minusDays((long) retentionDays + 1));
            oldLog.setLevel(LogLevel.INFO);
            oldLog.setLogger("TestLogger");
            oldLog.setMessage("Old log");
            logRepository.save(oldLog);

            long countBefore = logRepository.count();
            assertEquals(1, countBefore, "Should have 1 log entry before cleanup");

            cleanupService.deleteOldLogs();

            long countAfter = logRepository.count();
            assertEquals(0, countAfter, "Old log entry should be deleted");
        }

        @Test
        @Transactional
        void testDeleteOldLogs_KeepsRecentEntries() {
            LogEntry recentLog = new LogEntry(
                    "Recent log",
                    LogLevel.INFO,
                    OffsetDateTime.now(ZoneOffset.UTC).minusDays(10),
                    "test.logger",
                    null);
            logRepository.save(recentLog);

            long countBefore = logRepository.count();
            assertEquals(1, countBefore, "Should have 1 log entry before cleanup");

            cleanupService.deleteOldLogs();

            long countAfter = logRepository.count();
            assertEquals(1, countAfter, "Recent log entry should not be deleted");
        }

        @Test
        @Transactional
        void testDeleteOldLogs_DeletesOldKeepsRecent() {
            LogEntry oldLog1 = new LogEntry(
                    "Old log 1",
                    LogLevel.INFO,
                    OffsetDateTime.now(ZoneOffset.UTC).minusDays((long) retentionDays + 10),
                    "test.logger",
                    null);

            LogEntry oldLog2 = new LogEntry(
                    "Old log 2",
                    LogLevel.ERROR,
                    OffsetDateTime.now(ZoneOffset.UTC).minusDays((long) retentionDays + 5),
                    "test.logger",
                    "Exception stack trace");
            logRepository.save(oldLog1);
            logRepository.save(oldLog2);

            LogEntry recentLog1 = new LogEntry(
                    "Recent log 1",
                    LogLevel.INFO,
                    OffsetDateTime.now(ZoneOffset.UTC).minusDays(10),
                    "test.logger",
                    null);
            LogEntry recentLog2 = new LogEntry(
                    "Recent log 2",
                    LogLevel.WARN,
                    OffsetDateTime.now(ZoneOffset.UTC).minusDays(1),
                    "test.logger",
                    null);
            logRepository.save(recentLog1);
            logRepository.save(recentLog2);

            long countBefore = logRepository.count();
            assertEquals(4, countBefore, "Should have 4 log entries before cleanup");

            cleanupService.deleteOldLogs();

            long countAfter = logRepository.count();
            assertEquals(2, countAfter, "Should have 2 recent log entries after cleanup");
        }

        @Test
        @Transactional
        void testDeleteOldLogs_WithEmptyDatabase() {
            long countBefore = logRepository.count();
            assertEquals(0, countBefore, "Database should be empty");

            cleanupService.deleteOldLogs();

            long countAfter = logRepository.count();
            assertEquals(0, countAfter, "Database should still be empty");
        }

        @Test
        void cronExpressionShouldFireDailyAt2Am() {
            CronExpression cron = CronExpression.parse(cronExpression);

            LocalDateTime now = LocalDateTime.of(2026, 1, 1, 1, 59, 0);
            LocalDateTime next = cron.next(now);

            assertEquals(LocalDateTime.of(2026, 1, 1, 2, 0, 0), next);

            now = LocalDateTime.of(2026, 1, 2, 1, 59, 0);
            next = cron.next(now);

            assertEquals(LocalDateTime.of(2026, 1, 2, 2, 0, 0), next);
        }
    }

    @Nested
    @ExtendWith(MockitoExtension.class)
    class CleanupWithMocksTests {

        @Mock
        private FailedLoginRepository failedLoginRepository;

        @Mock
        private PasswordResetTokenRepository passwordResetTokenRepository;

        @Mock
        private EmailChangeTokenRepository emailChangeTokenRepository;

        @Mock
        private JWTRefreshTokenRepository jwtRefreshTokenRepository;

        @Mock
        private LogRepository logRepository;

        private CleanupService cleanupService;

        @BeforeEach
        void setUp() {
            cleanupService = new CleanupService(
                    failedLoginRepository,
                    passwordResetTokenRepository,
                    emailChangeTokenRepository,
                    jwtRefreshTokenRepository,
                    logRepository);
        }

        @Test
        void cleanup_callsRepositoriesInExpectedOrderWithExpectedInstants() {
            Instant beforeCall = Instant.now();

            cleanupService.cleanup();

            Instant afterCall = Instant.now();

            ArgumentCaptor<Instant> failedLoginCutoffCaptor = ArgumentCaptor.forClass(Instant.class);
            ArgumentCaptor<Instant> passwordResetNowCaptor = ArgumentCaptor.forClass(Instant.class);
            ArgumentCaptor<Instant> refreshTokenNowCaptor = ArgumentCaptor.forClass(Instant.class);

            InOrder inOrder = inOrder(
                    failedLoginRepository,
                    passwordResetTokenRepository,
                    emailChangeTokenRepository,
                    jwtRefreshTokenRepository);
            inOrder.verify(failedLoginRepository).deleteByTimestampBefore(failedLoginCutoffCaptor.capture());
            inOrder.verify(passwordResetTokenRepository).deleteByExpiryDateBefore(passwordResetNowCaptor.capture());
            inOrder.verify(emailChangeTokenRepository).deleteByExpiryDateBefore(passwordResetNowCaptor.capture());
            inOrder.verify(jwtRefreshTokenRepository).deleteByRevokedTrue();
            inOrder.verify(jwtRefreshTokenRepository).deleteByExpiryDateBefore(refreshTokenNowCaptor.capture());
            inOrder.verifyNoMoreInteractions();

            Instant failedLoginCutoff = failedLoginCutoffCaptor.getValue();
            Instant passwordResetNow = passwordResetNowCaptor.getValue();
            Instant refreshTokenNow = refreshTokenNowCaptor.getValue();

            assertFalse(failedLoginCutoff.isBefore(beforeCall.minus(Duration.ofHours(24))));
            assertFalse(failedLoginCutoff.isAfter(afterCall.minus(Duration.ofHours(24))));

            assertFalse(passwordResetNow.isBefore(beforeCall));
            assertFalse(passwordResetNow.isAfter(afterCall));

            assertFalse(refreshTokenNow.isBefore(beforeCall));
            assertFalse(refreshTokenNow.isAfter(afterCall));

            assertEquals(passwordResetNow, refreshTokenNow);
        }

        @Test
        void cleanup_callsEachDeleteOperationExactlyOnce() {
            cleanupService.cleanup();

            verify(failedLoginRepository, times(1))
                    .deleteByTimestampBefore(org.mockito.ArgumentMatchers.any(Instant.class));
            verify(passwordResetTokenRepository, times(1))
                    .deleteByExpiryDateBefore(org.mockito.ArgumentMatchers.any(Instant.class));
            verify(emailChangeTokenRepository, times(1))
                    .deleteByExpiryDateBefore(org.mockito.ArgumentMatchers.any(Instant.class));
            verify(jwtRefreshTokenRepository, times(1)).deleteByRevokedTrue();
            verify(jwtRefreshTokenRepository, times(1))
                    .deleteByExpiryDateBefore(org.mockito.ArgumentMatchers.any(Instant.class));
        }
    }
}
