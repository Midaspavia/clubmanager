package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.EventType;
import ch.ssgn.clubmanager.backend.entity.Group;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class EventSpecification {

    private EventSpecification() {}

    /**
     * List upcoming events starting from today.
     *
     * @return Specification for upcoming events.
     */
    public static Specification<Event> upcomingEvents() {
        return (Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            applyDistinctIfNeeded(query);
            applyOrderByStartTime(query, cb, root);
            return cb.greaterThanOrEqualTo(
                    root.get("startTime"), LocalDate.now().atStartOfDay());
        };
    }

    /**
     * Restrict events to those visible for the given member (organiser or participant).
     *
     * @param memberId member identifier of the requester
     * @return Specification for requester-visible events.
     */
    public static Specification<Event> visibleToMember(UUID memberId) {
        return (Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            applyDistinctIfNeeded(query);

            List<Predicate> visibilityPredicates = new ArrayList<>();
            visibilityPredicates.add(cb.equal(root.get("organiser").get("id"), memberId));
            visibilityPredicates.add(cb.equal(
                    root.join("eventEntries", JoinType.LEFT).get("member").get("id"), memberId));

            return cb.or(visibilityPredicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Search events for admin view.
     *
     * @param searchString Filter by name or location.
     * @param groupId Filter by group ID.
     * @param eventTypes Filter by event types.
     * @return Specification for event search.
     */
    public static Specification<Event> searchAdminEvents(
            String searchString, UUID groupId, List<EventType> eventTypes) {
        return (Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            applyEventTypeFilter(eventTypes, root, predicates);
            applySearchFilter(searchString, groupId, root, cb, predicates);
            applyOrderByStartTime(query, cb, root);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Search events for members view, filtering by visibility based on group memberships and event invitations.
     * Non-privileged users should only see events they are invited to or which they organise.
     *
     * @param searchString Filter by name or location.
     * @param groupId Filter by group ID.
     * @param eventTypes Filter by event types.
     * @param memberId User ID.
     * @return Specification for event visibility.
     */
    public static Specification<Event> searchMemberEvents(
            String searchString,
            UUID groupId,
            List<EventType> eventTypes,
            Collection<Group> memberGroups,
            UUID memberId) {
        return (Root<Event> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            applyVisibilityFilter(memberGroups, memberId, root, cb, predicates);
            applyEventTypeFilter(eventTypes, root, predicates);
            applySearchFilter(searchString, groupId, root, cb, predicates);
            applyOrderByStartTime(query, cb, root);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void applySearchFilter(
            String searchString, UUID groupId, Root<Event> root, CriteriaBuilder cb, List<Predicate> predicates) {
        if (searchString != null && !searchString.isBlank()) {
            String searchPattern = "%" + searchString.toLowerCase() + "%";
            Predicate nameMatch = cb.like(cb.lower(root.get("name")), searchPattern);
            Predicate locationMatch = cb.like(cb.lower(root.get("location").get("name")), searchPattern);

            predicates.add(cb.or(nameMatch, locationMatch));
        }
        if (groupId != null) {
            Predicate groupIdMatch = cb.equal(root.join("invitedGroups").get("id"), groupId);
            predicates.add(groupIdMatch);
        }
    }

    private static void applyVisibilityFilter(
            Collection<Group> memberGroups,
            UUID memberId,
            Root<Event> root,
            CriteriaBuilder cb,
            List<Predicate> predicates) {
        List<Predicate> visibilityPredicates = new ArrayList<>();

        // Limit the visibility to groups that the member is part of
        if (memberGroups != null && !memberGroups.isEmpty()) {
            visibilityPredicates.add(root.join("invitedGroups").in(memberGroups));
        }

        // Allows a member to see an event if they are directly invited or their group is invited
        if (memberId != null) {
            visibilityPredicates.add(cb.equal(
                    root.join("eventEntries", JoinType.LEFT).get("member").get("id"), memberId));
        }

        // Allows a member to see an event if they organise it
        if (memberId != null) {
            visibilityPredicates.add(cb.equal(root.get("organiser").get("id"), memberId));
        }

        if (!visibilityPredicates.isEmpty()) {
            predicates.add(cb.or(visibilityPredicates.toArray(new Predicate[0])));
        }
    }

    private static void applyEventTypeFilter(List<EventType> eventTypes, Root<Event> root, List<Predicate> predicates) {
        if (eventTypes != null && !eventTypes.isEmpty()) {
            predicates.add(root.get("type").in(eventTypes));
        }
    }

    private static void applyOrderByStartTime(CriteriaQuery<?> query, CriteriaBuilder cb, Root<Event> root) {
        // Order by start time if the query is not a count query
        if (query.getResultType() != Long.class && query.getResultType() != long.class) {
            query.orderBy(cb.asc(root.get("startTime")));
        }
    }

    private static void applyDistinctIfNeeded(CriteriaQuery<?> query) {
        query.distinct(true);
    }
}
