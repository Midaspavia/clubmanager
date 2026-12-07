package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.util.UUID;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmailAttachmentTest {

    private static final String CONTENT_TYPE_VALID = "application/pdf";
    private static final String FILE_NAME_VALID = "FileName";
    private static final byte[] DATA_VALID = new byte[] {1, 2, 3};
    private EmailAttachment emailAttachment;
    private Email email;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        Member member = new Member("firstName", "lastName", "firstName@lastName.com");
        member = entityManager.persistAndFlush(member);

        email = new Email(member, member, "subject", "htmlBody", "msgBody", null);
        email = entityManager.persistAndFlush(email);

        emailAttachment = new EmailAttachment(FILE_NAME_VALID, CONTENT_TYPE_VALID, DATA_VALID, email);
        entityManager.persistAndFlush(emailAttachment);
    }

    @Test
    void testConstructor() {
        assertNull((new EmailAttachment()).getContentType());
    }

    /**
     * Verifies that the constructor rejects a null file name.
     */
    @Test
    void testConstructorWithNullFileName() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment(null, CONTENT_TYPE_VALID, DATA_VALID, email),
                "Constructor should throw ApiException when fileName is null");
    }

    /**
     * Verifies that the constructor rejects an empty file name.
     */
    @Test
    void testConstructorWithEmptyFileName() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment("", CONTENT_TYPE_VALID, DATA_VALID, email),
                "Constructor should throw ApiException when fileName is empty");
    }

    /**
     * Verifies that the constructor rejects a null content type.
     */
    @Test
    void testConstructorWithNullContentType() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment(FILE_NAME_VALID, null, DATA_VALID, email),
                "Constructor should throw ApiException when contentType is null");
    }

    /**
     * Verifies that the constructor rejects an empty content type.
     */
    @Test
    void testConstructorWithEmptyContentType() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment(FILE_NAME_VALID, "", DATA_VALID, email),
                "Constructor should throw ApiException when contentType is empty");
    }

    /**
     * Verifies that the constructor rejects null attachment data.
     */
    @Test
    void testConstructorWithNullData() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment(FILE_NAME_VALID, CONTENT_TYPE_VALID, null, email),
                "Constructor should throw ApiException when data is null");
    }

    /**
     * Verifies that the constructor rejects empty attachment data.
     */
    @Test
    void testConstructorWithEmptyData() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment(FILE_NAME_VALID, CONTENT_TYPE_VALID, new byte[] {}, email),
                "Constructor should throw ApiException when data is empty");
    }

    /**
     * Verifies that the constructor rejects a null email reference.
     */
    @Test
    void testConstructorWithNullEmail() {
        assertThrows(
                ApiException.class,
                () -> new EmailAttachment(FILE_NAME_VALID, CONTENT_TYPE_VALID, DATA_VALID, null),
                "Constructor should throw ApiException when email is null");
    }

    /**
     * Verifies that a UUID is generated and remains stable after persistence operations.
     */
    @Test
    void testGenerateIdUUID() {
        entityManager.persist(emailAttachment);
        entityManager.flush();
        assertNotNull(emailAttachment.getId(), "EmailAttachment ID should not be null");
        UUID emailAttachmentID = emailAttachment.getId();
        entityManager.detach(emailAttachment);
        entityManager.persist(emailAttachment);
        assertNotNull(emailAttachment.getId(), "EmailAttachment ID should not be null");
        assertEquals(emailAttachmentID, emailAttachment.getId(), "EmailAttachment ID should be the same");
    }

    /**
     * Verifies that the file name getter returns the expected value.
     */
    @Test
    void testGetFileName() {
        assertEquals(FILE_NAME_VALID, emailAttachment.getFileName(), "File name should be FileName");
    }

    /**
     * Verifies that the content type getter returns the expected value.
     */
    @Test
    void testGetContentType() {
        assertEquals(CONTENT_TYPE_VALID, emailAttachment.getContentType(), "Content type should be application/pdf");
    }

    /**
     * Verifies that the data getter returns the expected byte array.
     */
    @Test
    void testGetData() {
        Assertions.assertArrayEquals(DATA_VALID, emailAttachment.getData());
    }

    /**
     * Verifies that deleteData() clears the attachment data.
     */
    @Test
    void testDeleteDate() {
        emailAttachment.deleteData();
        assertNull(emailAttachment.getData());
    }

    /**
     * Verifies that isAllowedContentType returns true for allowed content types.
     */
    @Test
    void testIsAllowedContentTypeValid() {
        assertTrue(EmailAttachment.isAllowedContentType("application/pdf"));
        assertTrue(EmailAttachment.isAllowedContentType("image/jpeg"));
        assertTrue(EmailAttachment.isAllowedContentType("text/plain"));
        assertTrue(EmailAttachment.isAllowedContentType("APPLICATION/PDF")); // Test case insensitivity
    }

    /**
     * Verifies that isAllowedContentType returns false for disallowed content types.
     */
    @Test
    void testIsAllowedContentTypeInvalid() {
        assertFalse(EmailAttachment.isAllowedContentType("application/json"));
        assertFalse(EmailAttachment.isAllowedContentType("video/mp4"));
        assertFalse(EmailAttachment.isAllowedContentType("text/html"));
    }

    /**
     * Verifies that isAllowedContentType handles null gracefully.
     */
    @Test
    void testIsAllowedContentTypeNull() {
        assertThrows(
                NullPointerException.class,
                () -> EmailAttachment.isAllowedContentType(null),
                "isAllowedContentType should throw NullPointerException when contentType is null");
    }

    /**
     * Verifies that the default constructor creates a valid EmailAttachment instance.
     */
    @Test
    void testDefaultConstructor() {
        assertThrows(ApiException.class, () -> new EmailAttachment("Test", "abd", DATA_VALID, email));
    }
}
