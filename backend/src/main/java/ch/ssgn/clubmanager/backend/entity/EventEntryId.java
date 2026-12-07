package ch.ssgn.clubmanager.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key for {@code EventEntry} JPA entity.
 */
public class EventEntryId implements Serializable {

    private UUID member;

    private UUID event;

    /**
     * Default constructor required by JPA.
     */
    public EventEntryId() {}

    /**
     * Create composite id from member and event identifiers.
     *
     * @param memberId UUID of member.
     * @param eventId  UUID of event.
     */
    public EventEntryId(UUID memberId, UUID eventId) {
        member = memberId;
        event = eventId;
    }

    /**
     * Equality based on both {@code memberId} and {@code eventId}.
     *
     * @param o other object to compare
     * @return {@code true} if both ids equal, otherwise {@code false}
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        EventEntryId entity = (EventEntryId) o;
        return Objects.equals(this.member, entity.member) && Objects.equals(this.event, entity.event);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int hashCode() {
        return Objects.hash(member, event);
    }
}
