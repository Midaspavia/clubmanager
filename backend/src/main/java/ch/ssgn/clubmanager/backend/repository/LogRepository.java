package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import ch.ssgn.clubmanager.backend.entity.LogLevel;
import java.time.OffsetDateTime;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

/**
 * Repository interface for LogEntry entities.
 */
public interface LogRepository extends JpaRepository<LogEntry, UUID>, JpaSpecificationExecutor<LogEntry> {
    void deleteByTimestampBefore(OffsetDateTime date);

    long countByLevel(LogLevel level);
}
