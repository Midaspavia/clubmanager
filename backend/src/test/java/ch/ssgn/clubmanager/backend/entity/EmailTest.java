package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.time.LocalDateTime;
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
class EmailTest {

    private static final String MSG_BODY_VALID = "msgBody";
    private static final String HTML_BODY_VALID = "htmlBody";
    private static final String SUBJECT_VALID = "subject";
    private Email email;
    private Member member;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        member = new Member("firstName", "lastName", "firstName@lastName.com");
        member = entityManager.persistAndFlush(member);

        email = new Email(member, member, SUBJECT_VALID, HTML_BODY_VALID, MSG_BODY_VALID, null);
        email = entityManager.persistAndFlush(email);
    }

    /**
     * Verifies that the no-args constructor creates an email with a null HTML body.
     */
    @Test
    void testConstructor() {
        assertNull((new Email()).getHtmlBody());
    }

    /**
     * Verifies that a UUID is generated and remains stable after persistence operations.
     */
    @Test
    void testGenerateIdUUID() {
        entityManager.persist(email);
        entityManager.flush();
        assertNotNull(email.getId(), "Email ID should not be null");
        UUID emailAttachmentID = email.getId();
        entityManager.detach(email);
        entityManager.persist(email);
        assertNotNull(email.getId(), "Email ID should not be null");
        assertEquals(emailAttachmentID, email.getId(), "Email ID should be the same");
    }

    /**
     * Verifies that the constructor creates a valid email with valid input values.
     */
    @Test
    void testConstructorValid() {
        Email emailTmp = new Email(member, member, SUBJECT_VALID, HTML_BODY_VALID, MSG_BODY_VALID, null);
        assertNotNull(emailTmp, "Constructor should not return null");
    }

    /**
     * Verifies that constructing an email with a null recipient throws an ApiException.
     */
    @Test
    void testConstructorRecipientNull() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email((Member) null, member, SUBJECT_VALID, HTML_BODY_VALID, MSG_BODY_VALID, null),
                "Constructor should throw ApiException when recipient is null");
    }

    /**
     * Verifies that constructing an email with a null sender throws an ApiException.
     */
    @Test
    void testConstructorSenderNull() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, null, SUBJECT_VALID, HTML_BODY_VALID, MSG_BODY_VALID, null),
                "Constructor should throw ApiException when sender is null");
    }

    /**
     * Verifies that constructing an email with a null subject throws an ApiException.
     */
    @Test
    void testConstructorSubjectNull() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, member, null, HTML_BODY_VALID, MSG_BODY_VALID, null),
                "Constructor should throw ApiException when subject is null");
    }

    /**
     * Verifies that constructing an email with an empty subject throws an ApiException.
     */
    @Test
    void testConstructorSubjectEmpty() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, member, "", HTML_BODY_VALID, MSG_BODY_VALID, null),
                "Constructor should throw ApiException when subject is empty");
    }

    /**
     * Verifies that constructing an email with a null HTML body throws an ApiException.
     */
    @Test
    void testConstructorHtmlBodyNull() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, member, SUBJECT_VALID, null, MSG_BODY_VALID, null),
                "Constructor should throw ApiException when htmlBody is null");
    }

    /**
     * Verifies that constructing an email with an empty HTML body throws an ApiException.
     */
    @Test
    void testConstructorHtmlBodyEmpty() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, member, SUBJECT_VALID, "", MSG_BODY_VALID, null),
                "Constructor should throw ApiException when htmlBody is empty");
    }

    /**
     * Verifies that constructing an email with a null message body throws an ApiException.
     */
    @Test
    void testConstructorMsgBodyNull() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, member, SUBJECT_VALID, HTML_BODY_VALID, null, null),
                "Constructor should throw ApiException when msgBody is null");
    }

    /**
     * Verifies that constructing an email with an empty message body throws an ApiException.
     */
    @Test
    void testConstructorMsgBodyEmpty() {
        Assertions.assertThrows(
                ApiException.class,
                () -> new Email(member, member, SUBJECT_VALID, HTML_BODY_VALID, "", null),
                "Constructor should throw ApiException when msgBody is empty");
    }

    /**
     * Verifies that getRecipient returns the expected recipient member.
     */
    @Test
    void testGetRecipient() {
        assertEquals(member.getEmail(), email.getRecipientEmailAddress(), "Recipient should be the member");
    }

    /**
     * Verifies that getSender returns the expected sender member.
     */
    @Test
    void testGetSender() {
        assertEquals(member, email.getSender(), "Sender should be the member");
    }

    /**
     * Verifies that getSubject returns the expected subject value.
     */
    @Test
    void testGetSubject() {
        assertEquals(SUBJECT_VALID, email.getSubject(), "Subject should be subject");
    }

    /**
     * Verifies that getHtmlBody returns the expected HTML body value.
     */
    @Test
    void testGetHtmlBody() {
        assertEquals(HTML_BODY_VALID, email.getHtmlBody(), "HtmlBody should be htmlBody");
    }

    /**
     * Verifies that getMsgBody returns the expected message body value.
     */
    @Test
    void testGetMsgBody() {
        assertEquals(MSG_BODY_VALID, email.getMsgBody(), "MsgBody should be msgBody");
    }

    /**
     * Verifies that a new email has no attachments by default.
     */
    @Test
    void testGetAttachmentsNone() {
        assertEquals(0, email.getAttachments().size(), "Attachments should be empty");
    }

    /**
     * Verifies that persisted attachments are loaded and returned by getAttachments.
     */
    @Test
    void testGetAttachmentsPresent() {
        EmailAttachment emailAttachment = new EmailAttachment("fileName", "text/plain", new byte[] {1, 1, 1}, email);
        entityManager.persist(emailAttachment);
        entityManager.flush();
        entityManager.clear();
        Email reloaded = entityManager.find(Email.class, email.getId());
        if (reloaded == null) {
            Assertions.fail("Email not found");
        }
        assertEquals(1, reloaded.getAttachments().size(), "Attachments should be present");
    }

    /**
     * Verifies that setSentDate sets a non-null timestamp within the current execution window.
     */
    @Test
    void testSetSentDate() {
        LocalDateTime before = LocalDateTime.now();
        email.setSentDate();
        LocalDateTime after = LocalDateTime.now();
        assertNotNull(email.getSentDate(), "Sent date should not be null");
        assertTrue(
                before.isBefore(email.getSentDate()) || before.isEqual(email.getSentDate()),
                "Sent date should be before now");
        assertTrue(
                after.isAfter(email.getSentDate()) || after.isEqual(email.getSentDate()),
                "Sent date should be after now");
    }

    /**
     * Verifies that setErrorMessage stores and returns the provided error message.
     */
    @Test
    void testSetErrorMessage() {
        email.setErrorMessage("errorMessage");
        assertEquals("errorMessage", email.getErrorMessage(), "Error message should be errorMessage");
    }
}
