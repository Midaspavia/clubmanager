package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class EmailChangeTokenTest {

    private UserAccount userAccount;
    private Instant expiryDate;
    private String tokenHash;
    private String newEmail;
    private EmailChangeToken emailChangeToken;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        userAccount = new UserAccount("firstName@lastName.com");
        entityManager.persist(userAccount);
        entityManager.flush();

        expiryDate = Instant.now().plusSeconds(600);
        tokenHash = "test-token-hash";
        newEmail = "new@email.com";
        emailChangeToken = new EmailChangeToken(userAccount, newEmail, expiryDate, tokenHash);
    }

    @Test
    void testDefaultConstructor() {
        EmailChangeToken token = new EmailChangeToken();
        assertNotNull(token, "Email change token should not be null");
        assertNull(token.getUser(), "User should be null after default construction");
        assertNull(token.getTokenHash(), "Token hash should be null after default construction");
        assertNull(token.getNewEmail(), "New email should be null after default construction");
    }

    @Test
    void testConstructor() {
        assertNotNull(emailChangeToken, "Email change token should not be null");
        assertEquals(userAccount, emailChangeToken.getUser(), "User should be the same");
        assertEquals(tokenHash, emailChangeToken.getTokenHash(), "Token hash should be the same");
        assertEquals(newEmail, emailChangeToken.getNewEmail(), "New email should be the same");
    }

    @Test
    void testConstructorNullUser() {
        assertThrows(
                ApiException.class,
                () -> new EmailChangeToken(null, newEmail, expiryDate, tokenHash),
                "User should not be null");
    }

    @Test
    void testConstructorNullNewEmail() {
        assertThrows(
                ApiException.class,
                () -> new EmailChangeToken(userAccount, null, expiryDate, tokenHash),
                "New email should not be null");
    }

    @Test
    void testConstructorBlankNewEmail() {
        assertThrows(
                ApiException.class,
                () -> new EmailChangeToken(userAccount, "", expiryDate, tokenHash),
                "New email should not be blank");
    }

    @Test
    void testConstructorNullExpiryDate() {
        assertThrows(
                ApiException.class,
                () -> new EmailChangeToken(userAccount, newEmail, null, tokenHash),
                "Expiry date should not be null");
    }

    @Test
    void testConstructorNullTokenHash() {
        assertThrows(
                ApiException.class,
                () -> new EmailChangeToken(userAccount, newEmail, expiryDate, null),
                "Token hash should not be null");
    }
}
