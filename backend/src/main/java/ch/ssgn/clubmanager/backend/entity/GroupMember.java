package ch.ssgn.clubmanager.backend.entity;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@IdClass(GroupMemberId.class)
@Table(name = "group_member")
public class GroupMember {

    @Id
    @ManyToOne(optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @Id
    @ManyToOne(optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private Group group;

    @Column(name = "is_group_leader")
    private boolean isGroupLeader;

    /**
     * Default constructor for GroupMember.
     */
    protected GroupMember() {}

    /**
     * Constructor for groupMember.
     *
     * @param member        The member of the relation
     * @param group         The group of the relation
     * @param isGroupLeader True if member is group leader, otherwise false
     */
    public GroupMember(Member member, Group group, boolean isGroupLeader) {
        if (member == null) {
            throw new ApiException(ErrorCode.MEMBER_NULL);
        }
        if (group == null) {
            throw new ApiException(ErrorCode.GROUP_NULL);
        }
        this.member = member;
        this.group = group;
        this.isGroupLeader = isGroupLeader;
    }

    /**
     * Getter for the member of the relation.
     *
     * @return The member
     */
    public Member getMember() {
        return member;
    }

    /**
     * Getter for the group of the relation.
     *
     * @return The group
     */
    public Group getGroup() {
        return group;
    }

    /**
     * Getter for the group leader flag.
     *
     * @return True if member is group leader, otherwise false
     */
    public boolean isGroupLeader() {
        return isGroupLeader;
    }

    /**
     * Setter for the group leader flag.
     *
     * @param groupLeader True if member is group leader, otherwise false
     */
    public void setGroupLeader(boolean groupLeader) {
        isGroupLeader = groupLeader;
    }
}
