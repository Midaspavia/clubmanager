package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Repository for the User entity. */
public interface UserAccountRepository extends JpaRepository<UserAccount, UUID> {
    /**
     * Find a user by their email.
     * @param email email of the user
     * @return the user if found, otherwise an empty Optional
     */
    Optional<UserAccount> findByEmail(String email);

    /**
     * Check if an email already exists in the database.
     * @param email email to check
     * @return true if email exists, false otherwise
     */
    boolean existsByEmail(String email);

    /**
     * Check if at least one user account exists with the given role.
     * @param role role to check
     * @return true if at least one user account has this role
     */
    boolean existsByRole(Role role);
}
