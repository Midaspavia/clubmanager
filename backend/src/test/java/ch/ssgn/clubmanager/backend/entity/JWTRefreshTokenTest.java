package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.lang.reflect.Constructor;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class JWTRefreshTokenTest {

    private JWTRefreshToken jwtRefreshToken;
    private UserAccount userAccount;
    private Instant expiryDate;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        userAccount = new UserAccount("firstName@lastName.com");
        entityManager.persist(userAccount);
        entityManager.flush();
        Instant now = Instant.now();
        expiryDate = now.plusSeconds(100);
        jwtRefreshToken = new JWTRefreshToken(userAccount, expiryDate);
    }

    /**
     * Verifies that the constructor initializes a {@link JWTRefreshToken} with the given user and expiry date.
     */
    @Test
    void testConstructor() {
        assertNotNull(jwtRefreshToken, "User Account should not be null");
        assertEquals(jwtRefreshToken.getExpiryDate(), expiryDate, "Expiry Date should be the same");
        assertEquals(jwtRefreshToken.getUser(), userAccount, "User should be the same");
    }

    /**
     * Verifies that constructing a refresh token with a null user throws an {@link ApiException}.
     */
    @Test
    void testConstructorNullUser() {
        assertThrows(ApiException.class, () -> new JWTRefreshToken(null, expiryDate), "User should not be null");
    }

    /**
     * Verifies that constructing a refresh token with a null expiry date throws an {@link ApiException}.
     */
    @Test
    void testConstructorNullExpiryDate() {
        assertThrows(
                ApiException.class, () -> new JWTRefreshToken(userAccount, null), "Expiry Date should not be null");
    }

    /**
     * Verifies that a detached and re-persisted refresh token keeps the same UUID.
     */
    @Test
    void testGenerateIdUUID() {
        entityManager.persist(jwtRefreshToken);
        entityManager.flush();
        assertNotNull(jwtRefreshToken.getId(), "User Account ID should not be null");
        UUID userAccountId = jwtRefreshToken.getId();
        entityManager.detach(jwtRefreshToken);
        entityManager.persist(jwtRefreshToken);
        assertNotNull(jwtRefreshToken.getId(), "User Account ID should not be null");
        assertEquals(userAccountId, jwtRefreshToken.getId(), "User Account ID should be the same");
    }

    /**
     * Verifies that calling revoke marks the refresh token as revoked.
     */
    @Test
    void testRevoke() {
        assertFalse(jwtRefreshToken.isRevoked());
        jwtRefreshToken.revoke();
        assertTrue(jwtRefreshToken.isRevoked());
    }

    /**
     * Verifies that revoking an already revoked token keeps it revoked.
     */
    @Test
    void testRevokeTwice() {
        jwtRefreshToken.revoke();
        jwtRefreshToken.revoke();
        assertTrue(jwtRefreshToken.isRevoked());
    }

    /**
     * Tests the protected constructor.
     * @throws Exception if the constructor cannot be invoked
     */
    @Test
    void protectedConstructor_canBeInvoked() throws Exception {
        Constructor<JWTRefreshToken> ctor = JWTRefreshToken.class.getDeclaredConstructor();
        ctor.setAccessible(true); // bypass protected
        JWTRefreshToken token = ctor.newInstance();
        assertNotNull(token);
    }
}
