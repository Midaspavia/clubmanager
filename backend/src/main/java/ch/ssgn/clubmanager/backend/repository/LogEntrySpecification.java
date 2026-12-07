package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.LogEntry;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;

/**
 * Specification for filtering log entries.
 */
public final class LogEntrySpecification {

    private static final String TIMESTAMP = "timestamp";
    private static final String LEVEL = "level";
    private static final String MESSAGE = "message";
    private static final String LOGGER = "logger";
    private static final String EXCEPTION = "exception";

    private LogEntrySpecification() {}

    /**
     * Search log entries based on the given criteria and sort them by timestamp in descending order.
     *
     * @param type   the log level (e.g., INFO, ERROR)
     * @param from   the start date of the search range
     * @param to     the end date of the search range
     * @param search the search term (e.g., "error")
     * @return the specification for filtering log entries
     */
    public static Specification<LogEntry> searchLogEntries(
            String type, OffsetDateTime from, OffsetDateTime to, String search) {

        return (Root<LogEntry> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            applyType(type, root, cb, predicates);
            applyDateRange(from, to, root, cb, predicates);
            applySearch(search, root, cb, predicates);

            query.orderBy(cb.desc(root.get(TIMESTAMP)));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Apply the type filter to the query.
     *
     * @param type       the log level (e.g., INFO, ERROR)
     * @param root       the root of the query
     * @param cb         the criteria builder
     * @param predicates the list of predicates to add to
     */
    private static void applyType(String type, Root<LogEntry> root, CriteriaBuilder cb, List<Predicate> predicates) {
        if (type != null) {
            predicates.add(cb.equal(root.get(LEVEL), type));
        }
    }

    /**
     * Apply the date range filter to the query.
     *
     * @param from       the start date of the search range
     * @param to         the end date of the search range
     * @param root       the root of the query
     * @param cb         the criteria builder
     * @param predicates the list of predicates to add to
     */
    private static void applyDateRange(
            OffsetDateTime from,
            OffsetDateTime to,
            Root<LogEntry> root,
            CriteriaBuilder cb,
            List<Predicate> predicates) {
        if (from != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get(TIMESTAMP), from));
        }
        if (to != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get(TIMESTAMP), to));
        }
    }

    /**
     * Apply the search filter to the query.
     *
     * @param search     the search term (e.g., "error")
     * @param root       the root of the query
     * @param cb         the criteria builder
     * @param predicates the list of predicates to add to
     */
    private static void applySearch(
            String search, Root<LogEntry> root, CriteriaBuilder cb, List<Predicate> predicates) {
        if (search != null && !search.isBlank()) {
            String pattern = "%" + search.toLowerCase() + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(root.get(MESSAGE)), pattern),
                    cb.like(cb.lower(root.get(LOGGER)), pattern),
                    cb.like(cb.lower(root.get(EXCEPTION)), pattern)));
        }
    }
}
