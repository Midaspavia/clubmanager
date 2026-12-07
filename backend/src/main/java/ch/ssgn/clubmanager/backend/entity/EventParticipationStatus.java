package ch.ssgn.clubmanager.backend.entity;
/**
 * Participation status of a {@code Member} for an {@code Event}.
 */
public enum EventParticipationStatus {
    /** Member accepted invitation */
    ACCEPTED,
    /** Member declined invitation */
    DECLINED,
    /** Invitation pending or no response yet. Default when inviting members. */
    OPEN
}
