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
class PasswordResetTokenTest {

    private UserAccount userAccount;
    private Instant expiryDate;
    private String tokenHash;
    private PasswordResetToken passwordResetToken;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        userAccount = new UserAccount("firstName@lastName.com");
        entityManager.persist(userAccount);
        entityManager.flush();

        expiryDate = Instant.now().plusSeconds(600);
        tokenHash = "test-token-hash";
        passwordResetToken = new PasswordResetToken(userAccount, expiryDate, tokenHash);
    }

    @Test
    void testDefaultConstructor() {
        PasswordResetToken token = new PasswordResetToken();
        assertNotNull(token, "Password reset token should not be null");
        assertNull(token.getUser(), "User should be null after default construction");
        assertNull(token.getTokenHash(), "Token hash should be null after default construction");
    }

    @Test
    void testConstructor() {
        assertNotNull(passwordResetToken, "Password reset token should not be null");
        assertEquals(userAccount, passwordResetToken.getUser(), "User should be the same");
        assertEquals(tokenHash, passwordResetToken.getTokenHash(), "Token hash should be the same");
    }

    @Test
    void testConstructorNullUser() {
        assertThrows(
                ApiException.class,
                () -> new PasswordResetToken(null, expiryDate, tokenHash),
                "User should not be null");
    }

    @Test
    void testConstructorNullExpiryDate() {
        assertThrows(
                ApiException.class,
                () -> new PasswordResetToken(userAccount, null, tokenHash),
                "Expiry date should not be null");
    }

    @Test
    void testConstructorNullTokenHash() {
        assertThrows(
                ApiException.class,
                () -> new PasswordResetToken(userAccount, expiryDate, null),
                "Token hash should not be null");
    }
}
