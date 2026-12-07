package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

class EventUnitTest {

    @Test
    void generateId_assignsMissingIdAndGetIdReturnsIt() {
        Event event = new Event();

        assertNull(event.getId(), "New event should not have an id before persistence");

        ReflectionTestUtils.invokeMethod(event, "generateId");

        assertNotNull(event.getId(), "Generated id should be exposed through getId");
    }

    @Test
    void generateId_keepsExistingId() {
        Event event = new Event();
        Object existingId = java.util.UUID.randomUUID();
        ReflectionTestUtils.setField(event, "id", existingId);

        ReflectionTestUtils.invokeMethod(event, "generateId");

        assertSame(existingId, event.getId(), "Existing id should not be overwritten");
    }
}
