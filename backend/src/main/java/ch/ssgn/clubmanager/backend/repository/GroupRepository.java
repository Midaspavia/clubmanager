package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Group;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Repository for the Group entity.
 */
public interface GroupRepository extends JpaRepository<Group, UUID>, JpaSpecificationExecutor<Group> {

    /**
     * Returns the number of groups with the given short name.
     * @param shortName the short name to search for
     * @return number of groups matching this short name
     */
    long countByShortName(String shortName);
}
