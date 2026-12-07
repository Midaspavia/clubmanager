package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Repository for the Member entity.
 */
public interface MemberRepository extends JpaRepository<Member, UUID>, JpaSpecificationExecutor<Member> {
    /**
     * Find children of a guardian.
     * @param guardianId uuid of guardian
     * @return list of members who are children of the guardian
     */
    List<Member> findByGuardianId(UUID guardianId);

    /**
     * Find member by user account.
     *
     * @param userAccount the user account
     * @return the member
     */
    Optional<Member> findByUserAccount(UserAccount userAccount);

    /**
     * Finds the member linked to a specific user account identifier.
     *
     * @param userAccountId the identifier of the linked user account
     * @return the member linked to the given user account, if present
     */
    Optional<Member> findByUserAccountId(UUID userAccountId);

    /**
     * Checks if a member with the given email already exists.
     * @param email email of the member
     * @return true if a member with the given email already exists, false otherwise
     */
    boolean existsByEmail(String email);
}
