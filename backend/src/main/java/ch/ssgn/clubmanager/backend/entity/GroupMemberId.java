package ch.ssgn.clubmanager.backend.entity;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Composite primary key class for the GroupMember entity.
 * Represents a unique combination of a member and a group.
 */
public class GroupMemberId implements Serializable {

    private UUID member;

    private UUID group;

    /**
     * Default constructor for GroupMemberId.
     */
    public GroupMemberId() {}

    /**
     * Constructor for GroupMemberId.
     * @param memberId the member id
     * @param groupId the group id
     */
    public GroupMemberId(UUID memberId, UUID groupId) {
        this.member = memberId;
        this.group = groupId;
    }

    /**
     * Indicates whether some other object is "equal to" this one.
     * @param o   the reference object with which to compare.
     * @return true if this object is the same as the obj argument; false otherwise.
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof GroupMemberId other)) {
            return false;
        }

        return Objects.equals(member, other.member) && Objects.equals(group, other.group);
    }

    /**
     * Returns a hash code value for the object.
     * @return a hash code value for this object.
     */
    @Override
    public int hashCode() {
        return Objects.hash(member, group);
    }
}
