package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Represents one member's participation record for an Event.
 */
@Entity
@IdClass(EventEntryId.class)
@Table(name = "evententries")
public class EventEntry {

    @Column(name = "status")
    @Enumerated(EnumType.STRING)
    private EventParticipationStatus status;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Id
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    /**
     * Default constructor required by JPA.
     */
    public EventEntry() {}

    /**
     * Create a new event entry linking a member to an event
     *
     * @param member member to be invited/recorded
     * @param event  event the member is associated with
     * @param status status of the member's participation in the event
     *
     * @throws ApiException if {@code member} or {@code event} or {@code status} is null
     */
    public EventEntry(Member member, Event event, EventParticipationStatus status) {
        if (member == null) {
            throw new ApiException(ErrorCode.MEMBER_NULL);
        }
        if (event == null) {
            throw new ApiException(ErrorCode.EVENT_NULL);
        }
        if (status == null) {
            throw new ApiException(ErrorCode.EVENT_PARTICIPATION_STATUS_NULL);
        }
        this.member = member;
        this.status = status;
        this.event = event;
    }

    /**
     * Get participation status for this member/event pair.
     *
     * @return current {@link EventParticipationStatus}
     */
    public EventParticipationStatus getStatus() {
        return status;
    }

    /**
     * Update participation status.
     *
     * @param status new participation status (stored as string in DB)
     */
    public void setStatus(EventParticipationStatus status) {
        if (status == null) {
            throw new ApiException(ErrorCode.EVENT_PARTICIPATION_STATUS_NULL);
        }
        this.status = status;
    }

    /**
     * Get associated {@link Event}.
     *
     * @return event this entry refers to
     */
    public Event getEvent() {
        return event;
    }

    /**
     * Get associated {@link Member}.
     *
     * @return member for this event entry
     */
    public Member getMember() {
        return member;
    }
}
