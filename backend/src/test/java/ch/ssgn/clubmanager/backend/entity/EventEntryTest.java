package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.lang.reflect.Constructor;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class EventEntryTest {

    @Test
    void testConstructor() {
        Member member = new Member("John", "Doe", "john@example.com");
        Event event = new Event("Party", "Fun party", LocalDateTime.now());

        EventEntry entry = new EventEntry(member, event, EventParticipationStatus.OPEN);

        assertEquals(EventParticipationStatus.OPEN, entry.getStatus(), "Initial status should be OPEN");
        assertSame(member, entry.getMember(), "Member should be the same as provided");
        assertSame(event, entry.getEvent(), "Event should be the same as provided");
    }

    @Test
    void testConstructorFailsOnNull() {
        Event event = new Event("X", "Y", LocalDateTime.now());
        Member member = new Member("Bob", "Brown", "bob@example.com");

        assertThrows(
                ApiException.class,
                () -> new EventEntry(null, event, EventParticipationStatus.OPEN),
                "Constructor should throw if member is null");
        assertThrows(
                ApiException.class,
                () -> new EventEntry(member, null, EventParticipationStatus.OPEN),
                "Constructor should throw if event is null");
        assertThrows(
                ApiException.class,
                () -> new EventEntry(member, event, null),
                "Constructor should throw if status is null");
    }

    @Test
    void testSetStatus() {
        Event event = new Event("X", "Y", LocalDateTime.now());
        Member member = new Member("Bob", "Brown", "bob@example.com");

        EventEntry entry = new EventEntry(member, event, EventParticipationStatus.OPEN);

        assertThrows(ApiException.class, () -> entry.setStatus(null), "setStatus should throw if status is null");

        // Valid status change should work
        assertDoesNotThrow(
                () -> entry.setStatus(EventParticipationStatus.ACCEPTED),
                "setStatus should not throw for valid status");
        assertEquals(EventParticipationStatus.ACCEPTED, entry.getStatus(), "setStatus should be ACCEPTED");
    }

    /**
     * Tests the protected constructor.
     * @throws Exception if the constructor cannot be invoked
     */
    @Test
    void protectedConstructor_canBeInvoked() throws Exception {
        Constructor<EventEntry> ctor = EventEntry.class.getDeclaredConstructor();
        ctor.setAccessible(true); // bypass protected
        EventEntry entry = ctor.newInstance();
        assertNotNull(entry);
    }
}
