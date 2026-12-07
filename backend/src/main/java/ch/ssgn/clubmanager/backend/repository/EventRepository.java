package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.Member;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Repository for the Event entity.
 */
public interface EventRepository extends JpaRepository<Event, UUID>, JpaSpecificationExecutor<Event> {
    /**
     * Find all events by the organiser.
     *
     * @param organiser the organiser
     * @return all events by the organiser
     */
    Set<Event> findAllByOrganiser(Member organiser);
}
