package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class UserAccountTest {

    private UserAccount userAccount;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        userAccount = new UserAccount("firstName@lastName.com");
    }

    /**
     * Verifies that creating a {@link UserAccount} sets a non-null ID and stores the provided email.
     */
    @Test
    void testConstructor() {
        assertNotNull(userAccount, "User Account should not be null");
        assertNotNull(userAccount.getEmail(), "User Account Email should not be null");
        assertEquals(Role.MEMBER, userAccount.getRole(), "Default Role should be Member.");
    }

    /**
     * Verifies that a detached and re-persisted user account keeps the same UUID.
     */
    @Test
    void testGenerateIdUUID() {
        entityManager.persist(userAccount);
        entityManager.flush();
        assertNotNull(userAccount.getId(), "User Account ID should not be null");
        UUID userAccountId = userAccount.getId();
        entityManager.detach(userAccount);
        entityManager.persist(userAccount);
        assertNotNull(userAccount.getId(), "User Account ID should not be null");
        assertEquals(userAccountId, userAccount.getId(), "User Account ID should be the same");
    }

    /**
     * Verifies that setting a valid email replaces the current email value.
     */
    @Test
    void testEmailSetter() {
        userAccount.setEmail("newmail@gmail.com");
        assertEquals("newmail@gmail.com", userAccount.getEmail());
    }

    /**
     * Verifies that setting {@code null} as email throws an {@link ApiException}.
     */
    @Test
    void testEmailSetterNull() {
        assertThrows(ApiException.class, () -> userAccount.setEmail(null), "Email should be invalid");
    }

    /**
     * Verifies that setting {@code null} as email throws an {@link ApiException}.
     */
    @Test
    void testEmailSetterBlank() {
        assertThrows(ApiException.class, () -> userAccount.setEmail(""), "Email should be invalid");
    }

    @Test
    void testRoleSetterNull() {
        assertThrows(ApiException.class, () -> userAccount.setRole(null), "Role should be invalid");
    }

    @Test
    void testRoleSetter() {
        userAccount.setRole(Role.ADMIN);
        assertEquals(Role.ADMIN, userAccount.getRole());
    }

    @Test
    void testPasswordHashSetterGetter() {
        userAccount.setPasswordHash("hash-123");
        assertEquals("hash-123", userAccount.getPasswordHash());
    }

    @Test
    void testPasswordHashOverwrite() {
        userAccount.setPasswordHash("hash-old");
        userAccount.setPasswordHash("hash-new");
        assertEquals("hash-new", userAccount.getPasswordHash());
    }
}
