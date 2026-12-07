package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class GroupSpecification {

    private GroupSpecification() {}

    /**
     * List all groups ordered by name and short name.
     * @return Specification for group listing
     */
    public static Specification<Group> allGroupsOrderedByName() {
        return (Root<Group> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            applyOrdering(query, cb, root);
            return cb.conjunction();
        };
    }

    /**
     * Limits group selection to groups where the trainer is a member.
     * @param trainerId id of the trainer
     * @return Specification for groups visible to the trainer
     */
    public static Specification<Group> visibleToTrainer(UUID trainerId) {
        return (Root<Group> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            applyOrdering(query, cb, root);

            List<Predicate> predicates = new ArrayList<>();
            applyTrainerVisibilityFilter(trainerId, root, query, cb, predicates);
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Searches for matching groups by name or short name. Limits results when trainerId is provided.
     * @param searchString string to match against name and short name, case-insensitive
     * @param trainerId id of the trainer
     * @return Specification for searching groups with optional trainer visibility filter
     */
    public static Specification<Group> searchGroups(String searchString, UUID trainerId) {
        return (Root<Group> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            applyOrdering(query, cb, root);

            List<Predicate> predicates = new ArrayList<>();
            applySearchFilter(searchString, root, cb, predicates);
            applyTrainerVisibilityFilter(trainerId, root, query, cb, predicates);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static void applyOrdering(CriteriaQuery<?> query, CriteriaBuilder cb, Root<Group> root) {
        // Only order when the query is not a count query
        if (query.getResultType() != Long.class && query.getResultType() != long.class) {
            query.orderBy(cb.asc(root.get("name")), cb.asc(root.get("shortName")));
        }
    }

    private static void applySearchFilter(
            String searchString, Root<Group> root, CriteriaBuilder cb, List<Predicate> predicates) {
        if (searchString != null && !searchString.isBlank()) {
            String searchPattern = "%" + searchString.toLowerCase() + "%";
            Predicate nameMatch = cb.like(cb.lower(root.get("name")), searchPattern);
            Predicate shortNameMatch = cb.like(cb.lower(root.get("shortName")), searchPattern);
            predicates.add(cb.or(nameMatch, shortNameMatch));
        }
    }

    private static void applyTrainerVisibilityFilter(
            UUID trainerId, Root<Group> root, CriteriaQuery<?> query, CriteriaBuilder cb, List<Predicate> predicates) {
        if (trainerId == null) {
            return;
        }

        Subquery<Long> subquery = query.subquery(Long.class);
        Root<GroupMember> groupMemberRoot = subquery.from(GroupMember.class);

        Predicate groupMatch = cb.equal(groupMemberRoot.get("group"), root);
        Predicate trainerMatch = cb.equal(groupMemberRoot.get("member").get("id"), trainerId);

        subquery.select(cb.literal(1L)).where(cb.and(groupMatch, trainerMatch));
        predicates.add(cb.exists(subquery));
    }
}
