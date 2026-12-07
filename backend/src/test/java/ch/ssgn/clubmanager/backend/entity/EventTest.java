package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.*;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import jakarta.validation.ConstraintViolationException;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EventTest {

    @Autowired
    private TestEntityManager entityManager;

    private Member member;
    private Member member2;
    private Event event;
    private Group group;

    @BeforeEach
    void setUp() {
        event = new Event();
        member = new Member("John", "Doe", "john@doe.com");
        member2 = new Member("Jane", "Doe", "jane@doe.com");
        group = new Group("MyGroup", "desc", "MG");
        group.addMember(member, false);
    }

    @Test
    void testConstructor() {
        LocalDateTime startTime = LocalDateTime.of(2026, 1, 15, 10, 0);

        assertThrows(
                ApiException.class,
                () -> new Event("", "desc", startTime),
                "Constructor should throw ApiException for empty name");
        assertThrows(
                ApiException.class,
                () -> new Event(null, "desc", startTime),
                "Constructor should throw ApiException for null name");
        assertDoesNotThrow(
                () -> new Event("Event", "desc", startTime), "Constructor should not throw for valid parameters");
    }

    @Test
    void testGettersAndSetters() {
        Event ev = new Event();
        ev.setName("Party");
        ev.setDescription("Fun party");
        LocalDateTime start = LocalDateTime.parse("2026-01-01T10:00:00");
        LocalDateTime end = LocalDateTime.parse("2026-01-01T12:00:00");
        ev.setStartTime(start);
        ev.setEndTime(end);

        assertEquals("Party", ev.getName(), "Name should be 'Party'");
        assertEquals("Fun party", ev.getDescription(), "Description should be 'Fun party'");
        assertEquals(start, ev.getStartTime(), "Start time should match the set value");
        assertEquals(end, ev.getEndTime(), "End time should match the set value");
    }

    @Test
    void testGettersAndSettersNegative() {
        Event ev = new Event();
        // Name
        assertThrows(ApiException.class, () -> ev.setName(null), "Setting name to null should throw ApiException");
        assertThrows(
                ApiException.class, () -> ev.setName(""), "Setting name to empty string should throw ApiException");
        // Description
        assertDoesNotThrow(() -> ev.setDescription(null), "Setting description to null should not throw");
        assertDoesNotThrow(() -> ev.setDescription(""), "Setting description to empty string should not throw");
        // Start and end time
        assertThrows(
                ApiException.class,
                () -> ev.setStartTime(null),
                "Setting start time to null should throw ApiException");
        assertDoesNotThrow(() -> ev.setEndTime(null), "Setting end time to null should not throw");
        assertNull(ev.getEndTime(), "End time should be cleared when set to null");

        // End time before start time
        LocalDateTime start = LocalDateTime.parse("2026-01-01T10:00:00");
        assertDoesNotThrow(() -> ev.setStartTime(start), "Setting valid start time should not throw");
        LocalDateTime beforeStart = LocalDateTime.parse("2025-01-01T12:00:00");
        assertThrows(
                ApiException.class,
                () -> ev.setEndTime(beforeStart),
                "Setting end time before start time should throw ApiException");
        // Same time for start and end is allowed
        assertDoesNotThrow(() -> ev.setEndTime(start), "Setting end time equal to start time should not throw");
    }

    @Test
    void testNameSizeConstraintAllows100() {
        String name100 = "x".repeat(100);
        Event ev = new Event();
        ev.setName(name100);
        assertDoesNotThrow(() -> entityManager.persistAndFlush(ev), "Persisting should succeed for 100-char name");
    }

    @Test
    void testNameSizeConstraintRejects101() {
        String name101 = "x".repeat(101);
        Event ev = new Event();
        ev.setName(name101);
        assertThrows(
                ConstraintViolationException.class,
                () -> entityManager.persistAndFlush(ev),
                "Persisting should fail for 101-char name");
    }

    @Test
    void testReturnedSetsAreImmutable() {
        Event ev = new Event();
        Group g = new Group("G1", "desc", "S1");

        // event entries immutable
        assertThrows(
                UnsupportedOperationException.class, () -> ev.getEventEntries().add(null));
        assertThrows(
                UnsupportedOperationException.class, () -> ev.getEventEntries().remove(null));

        // group visibility immutable
        assertThrows(
                UnsupportedOperationException.class, () -> ev.getInvitedGroups().add(g));
        assertThrows(
                UnsupportedOperationException.class, () -> ev.getInvitedGroups().remove(g));

        // group's visible events immutable
        assertThrows(
                UnsupportedOperationException.class, () -> g.getVisibleEvents().add(ev));
        assertThrows(
                UnsupportedOperationException.class, () -> g.getVisibleEvents().remove(ev));
    }

    @Test
    void testInviteMemberCreatesEventEntry() {
        Event ev = new Event();
        Member m = new Member("John", "Doe", "john.doe@example.com");

        ev.inviteMember(m);

        assertEquals(1, ev.getEventEntries().size(), "One event entry expected after inviting a member");
        EventEntry entry = ev.getEventEntries().iterator().next();
        assertEquals(m, entry.getMember(), "EventEntry should reference invited member");
        assertEquals(ev, entry.getEvent(), "EventEntry should reference the event");
    }

    @Test
    void testInviteGroupAddsAllMembers() {
        Event ev = new Event();
        Group g = new Group("MyGroup", "desc", "MG");
        Member a = new Member("A", "One", "a.one@example.com");
        Member b = new Member("B", "Two", "b.two@example.com");

        g.addMember(a, false);
        g.addMember(b, false);

        ev.inviteGroup(g);

        assertEquals(2, ev.getEventEntries().size(), "Two event entries expected after inviting group");
        // ensure both members present
        assertTrue(ev.getEventEntries().stream().anyMatch(e -> e.getMember().equals(a)));
        assertTrue(ev.getEventEntries().stream().anyMatch(e -> e.getMember().equals(b)));
    }

    @Test
    void testInviteGroupSyncsBothSides() {
        Event ev = new Event();
        Group g = new Group("VisibleGroup", "d", "VG");

        ev.inviteGroup(g);

        assertTrue(ev.getInvitedGroups().contains(g), "Event should be visible to group");
        assertTrue(g.getVisibleEvents().contains(ev), "Group should list event as visible");

        ev.removeGroup(g);
        assertFalse(ev.getInvitedGroups().contains(g), "Event group invitation removed");
        assertFalse(g.getVisibleEvents().contains(ev), "Group no longer lists event");

        ev.removeGroup(g);
    }

    @Test
    void testEndDateBeforeStartDate() {
        LocalDateTime start = LocalDateTime.parse("2026-01-01T10:00:00");
        event.setStartTime(start);
        LocalDateTime end = LocalDateTime.parse("2025-01-01T12:00:00");
        assertThrows(
                ApiException.class,
                () -> event.setEndTime(end),
                "Setting end time before implicit start time should throw");
    }

    @Test
    void testInviteMembers() {
        event.inviteMembers(List.of(member, member2));
        assertEquals(2, event.getEventEntries().size(), "Two event entries expected after inviting a member");
    }

    @Test
    void testInviteGroups() {
        event.inviteGroups(List.of(group));
        assertEquals(1, event.getEventEntries().size(), "One event entry expected after inviting a group");
    }

    @Test
    void testRemoveMember() {
        event.inviteMembers(List.of(member, member2));
        assertEquals(2, event.getEventEntries().size(), "Two event entries expected after inviting a member");
        event.removeMember(member);
        assertEquals(1, event.getEventEntries().size(), "Two event entries expected after removing a member");
    }

    @Test
    void testRemoveMembers() {
        event.inviteMembers(List.of(member, member2));
        assertEquals(2, event.getEventEntries().size(), "Two event entries expected after inviting a member");
        event.removeMembers(List.of(member));
        assertEquals(1, event.getEventEntries().size(), "Two event entries expected after removing a member");
    }

    @Test
    void testRemoveGroup() {
        event.inviteMembers(List.of(member, member2));
        assertEquals(2, event.getEventEntries().size(), "Two event entries expected after inviting a member");
        event.removeGroup(group);
        assertEquals(1, event.getEventEntries().size(), "Two event entries expected after removing a group");
    }

    @Test
    void testRemoveGroups() {
        event.inviteMembers(List.of(member, member2));
        assertEquals(2, event.getEventEntries().size(), "Two event entries expected after inviting a member");
        event.removeGroups(List.of(group));
        assertEquals(1, event.getEventEntries().size(), "Two event entries expected after removing a group");
    }
}
