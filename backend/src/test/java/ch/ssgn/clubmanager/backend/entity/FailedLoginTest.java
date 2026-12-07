package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class FailedLoginTest {

    @Test
    void testDefaultConstructor() {
        FailedLogin failedLogin = new FailedLogin();
        assertNotNull(failedLogin);
    }

    @Test
    void testConstructorWithNullIpAddressThrowsException() {
        assertThrows(ApiException.class, () -> new FailedLogin(null, null));
    }

    @Test
    void testConstructorWithEmptyIpAddressThrowsException() {
        assertThrows(ApiException.class, () -> new FailedLogin("", null));
    }

    @Test
    void testConstructorWithBlankIpAddressThrowsException() {
        assertThrows(ApiException.class, () -> new FailedLogin("   ", null));
    }

    @Test
    void testConstructorWithValidIpAndUserAccountSetsUserAccount() {
        UserAccount userAccount = new UserAccount();

        FailedLogin failedLogin = assertDoesNotThrow(() -> new FailedLogin("127.0.0.1", userAccount));

        assertSame(userAccount, ReflectionTestUtils.getField(failedLogin, "userAccount"));
    }

    @Test
    void testConstructorWithValidIpAndNullUserAccount() {
        FailedLogin failedLogin = assertDoesNotThrow(() -> new FailedLogin("127.0.0.1", null));
        assertNull(ReflectionTestUtils.getField(failedLogin, "userAccount"));
    }

    @Test
    void testPrePersistSetsIdAndTimestampWhenNull() {
        FailedLogin failedLogin = new FailedLogin();
        Instant before = Instant.now();

        failedLogin.prePersist();

        UUID id = (UUID) ReflectionTestUtils.getField(failedLogin, "id");
        Instant timestamp = (Instant) ReflectionTestUtils.getField(failedLogin, "timestamp");

        assertNotNull(id);
        assertNotNull(timestamp);
        assertTrue(!timestamp.isBefore(before), "Timestamp should not be before prePersist invocation");
    }

    @Test
    void testPrePersistDoesNotOverwriteExistingIdAndTimestamp() {
        FailedLogin failedLogin = new FailedLogin();
        UUID existingId = UUID.randomUUID();
        Instant existingTimestamp = Instant.parse("2026-01-01T00:00:00Z");

        ReflectionTestUtils.setField(failedLogin, "id", existingId);
        ReflectionTestUtils.setField(failedLogin, "timestamp", existingTimestamp);

        failedLogin.prePersist();

        assertEquals(existingId, ReflectionTestUtils.getField(failedLogin, "id"));
        assertEquals(existingTimestamp, ReflectionTestUtils.getField(failedLogin, "timestamp"));
    }
}
