package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.EventEntry;
import ch.ssgn.clubmanager.backend.entity.EventEntryId;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for the EventEntry entity.
 */
public interface EventEntryRepository extends JpaRepository<EventEntry, EventEntryId> {}
