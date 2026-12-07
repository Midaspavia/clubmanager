package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Domain entity representing an event.
 */
@Entity
@Table(name = "events")
public class Event {

    @Id
    private UUID id;

    @Size(max = 100)
    @Column(name = "name", length = 100)
    private String name;

    @Column(name = "description", length = 2000)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    private EventType type;

    @Column(name = "start_time")
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "assembly_time")
    private LocalDateTime assemblyTime;

    @Embedded
    private EventLocation location;

    @Column(name = "registration_deadline")
    private LocalDate registrationDeadline;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "organiser_id")
    private Member organiser;

    @Column(name = "material", length = 1000)
    private String material;

    @Column(name = "misc", length = 1000)
    private String misc;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    private final Set<EventEntry> eventEntries = new HashSet<>();

    @ManyToMany
    @JoinTable(
            name = "event_invited_group",
            joinColumns = @JoinColumn(name = "event_id"),
            inverseJoinColumns = @JoinColumn(name = "group_id"))
    private final Set<Group> invitedGroups = new HashSet<>();

    /**
     * Default constructor required by JPA.
     */
    public Event() {}

    /**
     * Convenience constructor for creating new Event instances in code or tests.
     *
     * @param name human-readable name, may be validated elsewhere
     * @param description longer description text
     * @param startTime event start date and time
     */
    public Event(String name, String description, LocalDateTime startTime) {
        setName(name);
        this.description = description;
        setStartTime(startTime);
    }

    /**
     * Get the unique identifier of the event.
     *
     * @return event identifier
     */
    public UUID getId() {
        return id;
    }

    /**
     * Get event name.
     *
     * @return current name
     */
    public String getName() {
        return name;
    }

    /**
     * Set event name.
     *
     * @param name new name
     */
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.EVENT_NAME_NULL);
        }
        this.name = name;
    }

    /**
     * Get event description.
     *
     * @return description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Set event description.
     *
     * @param description new description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Get event type.
     *
     * @return type
     */
    public EventType getType() {
        return type;
    }

    /**
     * Set event type.
     *
     * @param type new type
     */
    public void setType(EventType type) {
        this.type = type;
    }

    /**
     * Get event start date and time.
     *
     * @return start date and time
     */
    public LocalDateTime getStartTime() {
        return startTime;
    }

    /**
     * Set event start date and time.
     *
     * @param startTime new start date and time
     */
    public void setStartTime(LocalDateTime startTime) {
        if (startTime == null) {
            throw new ApiException(ErrorCode.EVENT_DATE_NULL);
        }
        this.startTime = startTime;
    }

    /**
     * Get event end date and time.
     *
     * @return end date and time
     */
    public LocalDateTime getEndTime() {
        return endTime;
    }

    /**
     * Set event end date and time.
     *
     * @param endTime new end date and time
     */
    public void setEndTime(LocalDateTime endTime) {
        if (endTime == null) {
            this.endTime = null;
            return;
        }
        if (startTime != null && endTime.isBefore(startTime)) {
            throw new ApiException(ErrorCode.EVENT_END_BEFORE_START);
        }
        this.endTime = endTime;
    }

    /**
     * Get event assembly date and time.
     *
     * @return assembly date and time
     */
    public LocalDateTime getAssemblyTime() {
        return assemblyTime;
    }

    /**
     * Set event assembly date and time.
     *
     * @param assemblyTime new assembly date and time
     */
    public void setAssemblyTime(LocalDateTime assemblyTime) {
        this.assemblyTime = assemblyTime;
    }

    /**
     * Get event location.
     *
     * @return location
     */
    public EventLocation getLocation() {
        return location;
    }

    /**
     * Set event location.
     *
     * @param location new location
     */
    public void setLocation(EventLocation location) {
        this.location = location;
    }

    /**
     * Get registration deadline.
     *
     * @return registration deadline
     */
    public LocalDate getRegistrationDeadline() {
        return registrationDeadline;
    }

    /**
     * Set registration deadline.
     *
     * @param registrationDeadline new registration deadline
     */
    public void setRegistrationDeadline(LocalDate registrationDeadline) {
        this.registrationDeadline = registrationDeadline;
    }

    /**
     * Get event organiser.
     *
     * @return organiser
     */
    public Member getOrganiser() {
        return organiser;
    }

    /**
     * Set event organiser.
     *
     * @param organiser new organiser
     */
    public void setOrganiser(Member organiser) {
        this.organiser = organiser;
    }

    /**
     * Get material list.
     *
     * @return material
     */
    public String getMaterial() {
        return material;
    }

    /**
     * Set material list.
     *
     * @param material new material
     */
    public void setMaterial(String material) {
        this.material = material;
    }

    /**
     * Get miscellaneous notes.
     *
     * @return misc
     */
    public String getMisc() {
        return misc;
    }

    /**
     * Set miscellaneous notes.
     *
     * @param misc new misc
     */
    public void setMisc(String misc) {
        this.misc = misc;
    }

    /**
     * Returns an immutable copy of participation entries for this event.
     *
     * @return unmodifiable set of {@link EventEntry}
     */
    public Set<EventEntry> getEventEntries() {
        return Set.copyOf(eventEntries);
    }

    /**
     * Set a participation status for a member.
     * The member must already be invited to this event, otherwise an exception is thrown.
     *
     * @param member member to set status for
     * @param status new status to set
     */
    public void setParticipationStatus(Member member, EventParticipationStatus status) {
        for (EventEntry entry : eventEntries) {
            if (entry.getMember().equals(member)) {
                entry.setStatus(status);
                return;
            }
        }
        throw new ApiException(ErrorCode.MEMBER_NOT_INVITED);
    }

    /**
     * Returns an immutable copy of groups that are invited to this event.
     *
     * @return unmodifiable set of {@link Group}
     */
    public Set<Group> getInvitedGroups() {
        return Set.copyOf(invitedGroups);
    }

    /**
     * Invite a single member to this event by creating an {@link EventEntry}.
     * Duplicate entries are ignored.
     *
     * @param member member to invite, must not be null
     */
    public void inviteMember(Member member) {
        if (eventEntries.stream().anyMatch(entry -> entry.getMember().equals(member))) {
            return;
        }
        EventEntry eventEntry = new EventEntry(member, this, EventParticipationStatus.OPEN);
        eventEntries.add(eventEntry);
    }

    /**
     * Invite multiple members to this event.
     * Duplicate entries are ignored.
     *
     * @param members iterable of members to invite
     */
    public void inviteMembers(Iterable<Member> members) {
        for (Member member : members) {
            inviteMember(member);
        }
    }

    /**
     * Invite all members of a group to this event.
     *
     * @param group group whose members should be invited
     */
    public void inviteGroup(Group group) {
        for (GroupMember groupMember : group.getGroupMemberships()) {
            inviteMember(groupMember.getMember());
        }
        invitedGroups.add(group);
        group.addVisibleEvent(this);
    }

    /**
     * Invite members from multiple groups.
     *
     * @param groups iterable of groups to invite
     */
    public void inviteGroups(Iterable<Group> groups) {
        for (Group group : groups) {
            inviteGroup(group);
        }
    }

    /**
     * Replaces all event invitations while preserving participation states for members
     * who remain invited after the update.
     *
     * @param groups invited groups after the update
     * @param members directly invited members after the update
     */
    public void syncInvitations(Iterable<Group> groups, Iterable<Member> members) {
        Map<UUID, EventParticipationStatus> existingStatuses = new HashMap<>();
        for (EventEntry entry : eventEntries) {
            existingStatuses.put(entry.getMember().getId(), entry.getStatus());
        }

        for (Group invitedGroup : Set.copyOf(invitedGroups)) {
            invitedGroup.removeVisibleEvent(this);
        }
        invitedGroups.clear();
        eventEntries.clear();

        for (Group group : groups) {
            invitedGroups.add(group);
            group.addVisibleEvent(this);
            for (GroupMember groupMember : group.getGroupMemberships()) {
                inviteMember(groupMember.getMember());
                setParticipationStatus(
                        groupMember.getMember(),
                        existingStatuses.getOrDefault(groupMember.getMember().getId(), EventParticipationStatus.OPEN));
            }
        }

        for (Member member : members) {
            inviteMember(member);
            setParticipationStatus(
                    member, existingStatuses.getOrDefault(member.getId(), EventParticipationStatus.OPEN));
        }
    }

    /**
     * Remove participation entry for given member if present.
     *
     * @param member member to remove
     * @return true if an entry was removed, false otherwise
     */
    public boolean removeMember(Member member) {
        return eventEntries.removeIf(entry -> entry.getMember().equals(member));
    }

    /**
     * Remove participation entries for multiple members.
     *
     * @param members iterable of members to remove
     */
    public void removeMembers(Iterable<Member> members) {
        for (Member member : members) {
            removeMember(member);
        }
    }

    /**
     * Remove all members that belong to given group from this event.
     *
     * @param group group whose members should be removed
     */
    public void removeGroup(Group group) {
        for (GroupMember groupMember : group.getGroupMemberships()) {
            removeMember(groupMember.getMember());
        }
        invitedGroups.remove(group);
        group.removeVisibleEvent(this);
    }

    /**
     * Remove all members that belong to multiple groups from this event.
     *
     * @param groups iterable of groups whose members should be removed
     */
    public void removeGroups(Iterable<Group> groups) {
        for (Group group : groups) {
            removeGroup(group);
        }
    }

    /**
     * Ensure entity has UUID primary key before being persisted.
     */
    @PrePersist
    private void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }
}
