package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class EventEntryIdTest {

    @Test
    void test_constructor() {
        EventEntryId entry = new EventEntryId(UUID.randomUUID(), UUID.randomUUID());
        assertNotNull(entry);
    }

    @Test
    void test_equals_same_object() {
        EventEntryId entry1 = new EventEntryId(UUID.randomUUID(), UUID.randomUUID());
        assertEquals(entry1, entry1);
    }

    @Test
    void test_equals_same_content() {
        UUID uuid1 = UUID.randomUUID();
        UUID uuid2 = UUID.randomUUID();
        EventEntryId entry1 = new EventEntryId(uuid1, uuid2);
        EventEntryId entry2 = new EventEntryId(uuid1, uuid2);
        assertEquals(entry1, entry2);
    }

    @Test
    void test_equals_null() {
        EventEntryId entry1 = new EventEntryId(UUID.randomUUID(), UUID.randomUUID());
        assertNotEquals(entry1, null);
    }

    @Test
    void test_equals_other() {
        EventEntryId entry1 = new EventEntryId(UUID.randomUUID(), UUID.randomUUID());
        assertNotEquals(entry1, "string");
    }

    @Test
    void test_equals_not_member() {
        UUID uuid1 = UUID.randomUUID();
        UUID uuid2 = UUID.randomUUID();
        UUID uuid3 = UUID.randomUUID();
        EventEntryId entry1 = new EventEntryId(uuid1, uuid2);
        EventEntryId entry2 = new EventEntryId(uuid3, uuid2);
        assertNotEquals(entry1, entry2);
    }

    @Test
    void test_equals_not_event() {
        UUID uuid1 = UUID.randomUUID();
        UUID uuid2 = UUID.randomUUID();
        UUID uuid3 = UUID.randomUUID();
        EventEntryId entry1 = new EventEntryId(uuid1, uuid2);
        EventEntryId entry2 = new EventEntryId(uuid1, uuid3);
        assertNotEquals(entry1, entry2);
    }

    @Test
    void test_hashCode() {
        UUID uuid1 = UUID.randomUUID();
        UUID uuid2 = UUID.randomUUID();
        EventEntryId entry1 = new EventEntryId(uuid1, uuid2);
        EventEntryId entry2 = new EventEntryId(uuid1, uuid2);
        assertEquals(entry1.hashCode(), entry2.hashCode());
    }
}
