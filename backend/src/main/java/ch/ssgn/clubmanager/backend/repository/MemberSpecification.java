package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Member;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class MemberSpecification {

    // Threshold for trigram similarity, the lower the value the more results match
    private static final double TRIGRAM_SIMILARITY = 0.3;
    private static final String GROUP_MEMBERSHIPS = "groupMemberships";
    private static final String GROUP = "group";
    private static final String ID = "id";
    private static final String FIRST_NAME = "firstName";
    private static final String LAST_NAME = "lastName";
    private static final String WORD_SIMILARITY = "word_similarity";

    private MemberSpecification() {
        // Private constructor to prevent instantiation
    }

    /**
     * Build search specification for members.
     */
    public static Specification<Member> searchMembers(
            String searchString, List<String> groupShortNames, LocalDate birthDateFrom, LocalDate birthDateTo) {
        return (Root<Member> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            applyGroupFilter(groupShortNames, root, predicates);
            applyDateFilter(birthDateFrom, birthDateTo, root, cb, predicates);

            // Only use DISTINCT when group filter creates joins that duplicate rows
            if (groupShortNames != null && !groupShortNames.isEmpty()) {
                query.distinct(true);
            }

            applySearchFilter(searchString, root, query, cb, predicates, groupShortNames);

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    /**
     * Limit results to members in groups the trainer belongs to.
     */
    public static Specification<Member> visibleToTrainer(UUID trainerId) {
        return (Root<Member> root, CriteriaQuery<?> query, CriteriaBuilder cb) -> {
            Subquery<UUID> subquery = query.subquery(UUID.class);
            Root<Member> trainer = subquery.from(Member.class);
            Join<Member, GroupMember> tgm = trainer.join(GROUP_MEMBERSHIPS);

            subquery.select(tgm.get(GROUP).get(ID)).where(cb.equal(trainer.get(ID), trainerId));

            Subquery<UUID> memberSubquery = query.subquery(UUID.class);
            Root<Member> m = memberSubquery.from(Member.class);
            Join<Member, GroupMember> mgm = m.join(GROUP_MEMBERSHIPS);
            memberSubquery.select(m.get(ID)).where(mgm.get(GROUP).get(ID).in(subquery));

            return root.get(ID).in(memberSubquery);
        };
    }

    /**
     * Filter by list of group short names.
     */
    private static void applyGroupFilter(List<String> groupShortNames, Root<Member> root, List<Predicate> predicates) {
        if (groupShortNames != null && !groupShortNames.isEmpty()) {
            Join<Member, GroupMember> groupMemberships = root.join(GROUP_MEMBERSHIPS, JoinType.INNER);
            Join<GroupMember, Group> group = groupMemberships.join(GROUP, JoinType.INNER);

            predicates.add(group.get("shortName").in(groupShortNames));
        }
    }

    /**
     * Filter by birthdate range.
     */
    private static void applyDateFilter(
            LocalDate birthDateFrom,
            LocalDate birthDateTo,
            Root<Member> root,
            CriteriaBuilder cb,
            List<Predicate> predicates) {
        if (birthDateFrom != null) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("birthDate"), birthDateFrom));
        }
        if (birthDateTo != null) {
            predicates.add(cb.lessThanOrEqualTo(root.get("birthDate"), birthDateTo));
        }
    }

    /**
     * Apply trigram search on full member name and fuzzy match email, address, phone number and AHV number.
     * Handles names with hyphens and spaces by checking partial name matches.
     */
    private static void applySearchFilter(
            String searchString,
            Root<Member> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            List<Predicate> predicates,
            List<String> groupShortNames) {
        if (searchString != null && !searchString.isBlank()) {
            String searchPattern = "%" + searchString.toLowerCase() + "%";
            Predicate emailMatch = cb.like(cb.lower(root.get("email")), searchPattern);
            Predicate streetMatch = cb.like(cb.lower(root.get("street")), searchPattern);
            Predicate cityMatch = cb.like(cb.lower(root.get("city")), searchPattern);
            Predicate postcodeMatch = cb.like(cb.lower(root.get("postcode")), searchPattern);
            Predicate countryMatch = cb.like(cb.lower(root.get("country")), searchPattern);
            Predicate phoneMatch = cb.like(cb.lower(root.get("phone")), searchPattern);
            Predicate ahvMatch = cb.like(cb.lower(root.get("ahv")), searchPattern);
            Predicate commentMatch = cb.like(cb.lower(root.get("comment")), searchPattern);

            Expression<String> fullName = cb.concat(cb.concat(root.get(FIRST_NAME), " "), root.get(LAST_NAME));
            Expression<Double> wordSimilarity =
                    cb.function(WORD_SIMILARITY, Double.class, fullName, cb.literal(searchString));
            Predicate trigramMatch = cb.greaterThanOrEqualTo(wordSimilarity, TRIGRAM_SIMILARITY);

            // Support searching for parts of hyphenated/spaced names
            // e.g., searching for "peter" should match "Hans-Peter"
            Predicate firstNameMatch = cb.like(cb.lower(root.get(FIRST_NAME)), searchPattern);
            Predicate lastNameMatch = cb.like(cb.lower(root.get(LAST_NAME)), searchPattern);

            predicates.add(cb.or(
                    emailMatch,
                    streetMatch,
                    cityMatch,
                    postcodeMatch,
                    countryMatch,
                    phoneMatch,
                    ahvMatch,
                    commentMatch,
                    trigramMatch,
                    firstNameMatch,
                    lastNameMatch));

            applySearchOrdering(query, root, cb, wordSimilarity, groupShortNames);
        }
    }

    /**
     * Apply ordering for search results by similarity or name.
     * Orders by similarity only when DISTINCT is not active (i.e., when no group filter is applied).
     * PostgreSQL doesn't allow ORDER BY computed expressions with DISTINCT unless they're in the SELECT list.
     */
    private static void applySearchOrdering(
            CriteriaQuery<?> query,
            Root<Member> root,
            CriteriaBuilder cb,
            Expression<Double> wordSimilarity,
            List<String> groupShortNames) {

        // Only order when the query is not a count query
        if (query.getResultType() != Long.class && query.getResultType() != long.class) {
            boolean isDistinct = groupShortNames != null && !groupShortNames.isEmpty();
            if (isDistinct) {
                // When DISTINCT is active, fall back to name ordering
                query.orderBy(cb.asc(root.get(LAST_NAME)), cb.asc(root.get(FIRST_NAME)));
            } else {
                // No DISTINCT, can safely order by computed similarity
                query.orderBy(cb.desc(wordSimilarity));
            }
        }
    }
}
