package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Entity
@Table(name = "groups")
public class Group {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_DESCRIPTION_LENGTH = 255;
    private static final int MAX_SHORT_NAME_LENGTH = 5;

    private static final Pattern COLOR_PATTERN = Pattern.compile("^#([A-Fa-f0-9]{6})$");
    private static final Pattern SHORT_NAME_PATTERN = Pattern.compile("^[A-Za-z0-9äöüÄÖÜ]{1,5}$");

    @Id
    private UUID id;

    @NotBlank(message = "Group name must not be empty")
    @Column(nullable = false, length = MAX_NAME_LENGTH)
    private String name;

    @Column()
    private String description;

    @NotBlank(message = "Short name must not be empty")
    @Column(nullable = false, length = MAX_SHORT_NAME_LENGTH)
    private String shortName;

    @Column(length = 7)
    private String color;

    @OneToMany(mappedBy = "group", cascade = CascadeType.ALL, orphanRemoval = true)
    private final Set<GroupMember> groupMemberships = new HashSet<>();

    @ManyToMany(mappedBy = "invitedGroups")
    private final Set<Event> visibleEvents = new HashSet<>();

    /**
     * Default constructor for Group.
     */
    protected Group() {}

    /**
     * Constructor for group.
     *
     * @param name        The name of the group
     * @param description The description of the group
     */
    public Group(String name, String description, String shortName) {
        setName(name);
        setDescription(description);
        setShortName(shortName);
    }

    @PrePersist
    private void generateId() {
        if (id == null) {
            id = UUID.randomUUID();
        }
    }

    /**
     * Getter for the id of the group.
     *
     * @return The id of the group
     */
    public UUID getId() {
        return id;
    }

    /**
     * Getter for the name of the group.
     *
     * @return The name of the group
     */
    public String getName() {
        return name;
    }

    /**
     * Setter for the name of the group.
     *
     * @param name The name of the group
     */
    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new ApiException(ErrorCode.GROUP_NAME_NULL);
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new ApiException(ErrorCode.GROUP_NAME_TOO_LONG);
        }
        this.name = name;
    }

    /**
     * Getter for the description of the group.
     *
     * @return The description of the group
     */
    public String getDescription() {
        return description;
    }

    /**
     * Setter for the description of the group.
     *
     * @param description The description of the group
     */
    public void setDescription(String description) {
        if (description != null && description.length() > MAX_DESCRIPTION_LENGTH) {
            throw new ApiException(ErrorCode.GROUP_DESCRIPTION_TOO_LONG);
        }
        this.description = description;
    }

    /**
     * Getter for the short name of the group.
     *
     * @return The short name of the group
     */
    public String getShortName() {
        return shortName;
    }

    /**
     * Setter for the short name of the group.
     *
     * @param shortName The short name of the group
     */
    public void setShortName(String shortName) {
        if (shortName == null || shortName.trim().isEmpty()) {
            throw new ApiException(ErrorCode.GROUP_SHORT_NAME_NULL);
        }
        if (!SHORT_NAME_PATTERN.matcher(shortName).matches()) {
            throw new ApiException(ErrorCode.GROUP_SHORT_NAME_INVALID);
        }
        this.shortName = shortName;
    }

    /**
     * Getter for the color of the group.
     *
     * @return The color of the group in hex format, e.g. #FFFFFF
     */
    public String getColor() {
        return color;
    }

    /**
     * Setter for the color of the group.
     *
     * @param color The color of the group in hex format, e.g. #FFFFFF
     */
    public void setColor(String color) {
        if (color != null && !COLOR_PATTERN.matcher(color).matches()) {
            throw new ApiException(ErrorCode.GROUP_COLOR_INVALID);
        }
        this.color = color;
    }

    /**
     * Getter for the group memberships of the group.
     *
     * @return The group memberships of the group
     */
    public List<GroupMember> getGroupMemberships() {
        return List.copyOf(groupMemberships);
    }

    /**
     * Getter for events visible to this group.
     *
     * @return set of visible events
     */
    public Set<Event> getVisibleEvents() {
        return Set.copyOf(visibleEvents);
    }

    // package-private helpers used by Event to keep both sides in sync
    protected void addVisibleEvent(Event event) {
        visibleEvents.add(event);
    }

    protected void removeVisibleEvent(Event event) {
        visibleEvents.remove(event);
    }

    /**
     * Adds a member to this group. Manages both sides of the relationship.
     *
     * @param member        The member to add must not be null.
     * @param isGroupLeader Whether the member is a group leader
     */
    public void addMember(Member member, boolean isGroupLeader) {
        if (member == null) {
            throw new ApiException(ErrorCode.MEMBER_NULL);
        }

        Optional<GroupMember> membership = groupMemberships.stream()
                .filter(existingGm -> existingGm.getMember().equals(member))
                .findFirst();

        if (membership.isPresent()) {
            // Update existing membership
            membership.get().setGroupLeader(isGroupLeader);
        } else {
            // Add new membership
            GroupMember gm = new GroupMember(member, this, isGroupLeader);
            groupMemberships.add(gm);
        }
    }

    /**
     * Removes a member from this group. Manages both sides of the relationship.
     * @param member The member to remove
     * @return {@code true} if the member was removed, otherwise {@code false}
     */
    public boolean removeMember(Member member) {
        return groupMemberships.removeIf(gm -> gm.getMember().equals(member));
    }

    /**
     * Removes all members from this group.
     */
    public void removeAllMembers() {
        groupMemberships.clear();
    }
}
