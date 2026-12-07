package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class GroupTest {

    private Group group;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        group = new Group("group1", "Description of group1", "grp1");
    }

    /**
     * Tests that a UUID is generated when a Group is persisted without an existing ID.
     */
    @Test
    void testConstructor() {
        group = new Group();
        assertNull(group.getName(), "First Name should be null");
        assertNull(group.getDescription(), "Last Name should be null");
        assertNull(group.getShortName(), "Short Name should be null");
    }

    @Test
    void testGenerateIdNoUUID() {
        entityManager.persist(group);
        entityManager.flush();
        assertNotNull(group.getId(), "Group ID should not be null");
    }

    /**
     * Tests that the same UUID is maintained when a Group is persisted multiple times.
     */
    @Test
    void testGenerateIdUUID() {
        entityManager.persist(group);
        entityManager.flush();
        assertNotNull(group.getId(), "Group ID should not be null");
        UUID groupID = group.getId();
        entityManager.detach(group);
        entityManager.persist(group);
        assertNotNull(group.getId(), "Group ID should not be null");
        assertEquals(groupID, group.getId(), "Group ID should be the same");
    }

    /**
     * Tests that the name getter returns the correct value.
     */
    @Test
    void testNameGetter() {
        assertEquals("group1", group.getName(), "Name should be group1");
    }

    /**
     * Tests that setting the name to null throws an ApiException.
     */
    @Test
    void testNameSetterNull() {
        ApiException ex = assertThrows(
                ApiException.class, () -> group.setName(null), "Setting name to null should throw an exception");
        assertEquals(ErrorCode.GROUP_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that setting the name to an empty string throws an ApiException.
     */
    @Test
    void testNameSetterEmpty() {
        ApiException ex = assertThrows(
                ApiException.class, () -> group.setName(""), "Setting name to empty string should throw an exception");
        assertEquals(ErrorCode.GROUP_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that setting the name to a string longer than 100 characters throws an ApiException.
     */
    @Test
    void testNameSetterTooLong() {
        String longName = "a".repeat(101);
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setName(longName),
                "Setting name to a string longer than 100 characters should throw an exception");
        assertEquals(ErrorCode.GROUP_NAME_TOO_LONG, ex.getErrorCode());
    }

    /**
     * Tests that setting the name to a string of exactly 100 characters is allowed.
     */
    @Test
    void testNameSetterMaxLength() {
        String longName = "a".repeat(100);
        group.setName(longName);
        assertEquals(longName, group.getName(), "Name should be set to the long string of 100 characters");
    }

    /**
     * Tests that the name can be updated successfully.
     */
    @Test
    void testNameSetter() {
        group.setName("newName");
        assertEquals("newName", group.getName(), "Name should be newName");
    }

    /**
     * Tests that the description getter returns the correct value.
     */
    @Test
    void testDescriptionGetter() {
        assertEquals("Description of group1", group.getDescription(), "Description should be 'Description of group1'");
    }

    /**
     * Tests that setting the description to null is allowed.
     */
    @Test
    void testDescriptionSetterNull() {
        group.setDescription(null);
        assertNull(group.getDescription(), "Description should be null");
    }

    /**
     * Tests that setting the description to an empty string is allowed.
     */
    @Test
    void testDescriptionSetterEmpty() {
        group.setDescription("");
        assertEquals("", group.getDescription(), "Description should be empty string");
    }

    /**
     * Tests that setting the description to a string longer than 255 characters throws an ApiException.
     */
    @Test
    void testDescriptionSetterTooLong() {
        String longDescription = "a".repeat(256);
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setDescription(longDescription),
                "Setting description to a string longer than 255 characters should throw an exception");
        assertEquals(ErrorCode.GROUP_DESCRIPTION_TOO_LONG, ex.getErrorCode());
    }

    @Test
    void testDescriptionSetterMaxLength() {
        String longDescription = "a".repeat(255);
        group.setDescription(longDescription);
        assertEquals(
                longDescription,
                group.getDescription(),
                "Description should be set to the long string of 255 characters");
    }

    /**
     * Tests that the description can be updated successfully.
     */
    @Test
    void testDescriptionSetter() {
        group.setDescription("New description");
        assertEquals("New description", group.getDescription(), "Description should be 'New description'");
    }

    /**
     * Tests that the short name getter returns the correct value.
     */
    @Test
    void testShortNameGetter() {
        assertEquals("grp1", group.getShortName(), "Short name should be grp1");
    }

    /**
     * Tests that setting the short name to null throws an ApiException.
     */
    @Test
    void testShortNameSetterNull() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setShortName(null),
                "Setting short name to null should throw an exception");
        assertEquals(ErrorCode.GROUP_SHORT_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that setting the short name to an empty string throws an ApiException.
     */
    @Test
    void testShortNameSetterEmpty() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setShortName(""),
                "Setting short name to empty string should throw an exception");
        assertEquals(ErrorCode.GROUP_SHORT_NAME_NULL, ex.getErrorCode());
    }

    /**
     * Tests that setting the short name to a string longer than 5 characters throws an ApiException.
     */
    @Test
    void testShortNameSetterTooLong() {
        String longShortName = "a".repeat(6);
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setShortName(longShortName),
                "Setting short name to a string longer than 5 characters should throw an exception");
        assertEquals(ErrorCode.GROUP_SHORT_NAME_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that setting the short name to a string of exactly 5 characters is allowed.
     */
    @Test
    void testShortNameSetterMaxLength() {
        String longShortName = "a".repeat(5);
        group.setShortName(longShortName);
        assertEquals(
                longShortName, group.getShortName(), "Short name should be set to the long string of 5 characters");
    }

    /**
     * Tests that setting the short name to a string of only whitespace throws an ApiException.
     */
    @Test
    void testShortNameSetterWhitespace() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setShortName("a b c"),
                "Setting short name to a string of only whitespace should throw an exception");
        assertEquals(ErrorCode.GROUP_SHORT_NAME_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that setting the short name to a string with special characters throws an ApiException.
     */
    @Test
    void testShortNameSetterSpecialCharacters() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setShortName("a%/!_"),
                "Setting short name to a string with special characters should throw an exception");
        assertEquals(ErrorCode.GROUP_SHORT_NAME_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that the short name can be updated successfully.
     */
    @Test
    void testShortNameSetter() {
        group.setShortName("PSG98");
        assertEquals("PSG98", group.getShortName(), "Short name should be PSG");
    }

    /**
     * Tests that the color getter returns null by default.
     */
    @Test
    void testColorGetter() {
        assertNull(group.getColor(), "Color should be null by default");
    }

    /**
     * Tests that setting the color to null is allowed.
     */
    @Test
    void testColorSetterNull() {
        group.setColor(null);
        assertNull(group.getColor(), "Color should be null after setting to null");
    }

    /**
     * Tests that setting the color to an empty string throws an ApiException.
     */
    @Test
    void testColorSetterEmpty() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setColor(""),
                "Setting color to empty string should throw an exception");
        assertEquals(ErrorCode.GROUP_COLOR_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that setting the color to an invalid format throws an ApiException.
     */
    @Test
    void testColorSetterInvalidFormat() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setColor("invalidColor"),
                "Setting color to an invalid format should throw an exception");
        assertEquals(ErrorCode.GROUP_COLOR_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that setting the color to a string with invalid length throws an ApiException.
     */
    @Test
    void testColorSetterInvalidLength() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setColor("#FFF"),
                "Setting color to a string with invalid length should throw an exception");
        assertEquals(ErrorCode.GROUP_COLOR_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that setting the color to a string with invalid characters throws an ApiException.
     */
    @Test
    void testColorSetterInvalidCharacters() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> group.setColor("#GGGGGG"),
                "Setting color to a string with invalid characters should throw an exception");
        assertEquals(ErrorCode.GROUP_COLOR_INVALID, ex.getErrorCode());
        ex = assertThrows(
                ApiException.class,
                () -> group.setColor("#12345G"),
                "Setting color to a string with invalid characters should throw an exception");
        assertEquals(ErrorCode.GROUP_COLOR_INVALID, ex.getErrorCode());
        ex = assertThrows(
                ApiException.class,
                () -> group.setColor("3234567"),
                "Setting color to a string with invalid characters should throw an exception");
        assertEquals(ErrorCode.GROUP_COLOR_INVALID, ex.getErrorCode());
    }

    /**
     * Tests that setting the color to a valid hex string updates the color successfully.
     */
    @Test
    void testColorSetterValid() {
        group.setColor("#FF5733");
        assertEquals("#FF5733", group.getColor(), "Color should be set to #FF5733");
        group.setColor("#abcdef");
        assertEquals("#abcdef", group.getColor(), "Color should be set to #abcdef");
    }

    /**
     * Tests that the group memberships getter returns an empty list when no memberships are added.
     */
    @Test
    void testGroupMembershipsGetter() {
        assertNotNull(group.getGroupMemberships(), "Group memberships should not be null");
        assertEquals(0, group.getGroupMemberships().size(), "Group memberships should be empty");
    }

    /**
     * Tests that adding a null member to the group throws an ApiException.
     */
    @Test
    void testGroupAddMemberNull() {
        ApiException ex = assertThrows(
                ApiException.class, () -> group.addMember(null, true), "Adding null member should throw an exception");
        assertEquals(ErrorCode.MEMBER_NULL, ex.getErrorCode());
    }
}
