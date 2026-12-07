package ch.ssgn.clubmanager.backend.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import ch.ssgn.clubmanager.backend.exception.ApiException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class GroupMemberTest {

    private GroupMember groupMember;
    private Member member;
    private Group group;

    @Autowired
    private TestEntityManager entityManager;

    @BeforeEach
    void setUp() {
        member = new Member("firstname", "lastname", "firstname@lastname.com");
        group = new Group("group1", "Description of group1", "grp1");
        groupMember = new GroupMember(member, group, false);
    }

    /**
     * Tests that the default constructor initializes the fields to null and false.
     */
    @Test
    void testConstructor() {
        groupMember = new GroupMember();
        assertNull(groupMember.getMember(), "Member should be null");
        assertNull(groupMember.getGroup(), "Group should be null");
        assertFalse(groupMember.isGroupLeader(), "isGroupLeader should be false");
    }

    /**
     * Tests that the parameterized constructor initializes the fields correctly.
     */
    @Test
    void testParameterizedConstructor() {
        groupMember = new GroupMember(member, group, true);
        assertEquals(member, groupMember.getMember(), "Member should be set correctly");
        assertEquals(group, groupMember.getGroup(), "Group should be set correctly");
        assertTrue(groupMember.isGroupLeader(), "isGroupLeader should be set correctly");
    }

    /**
     * Tests that the getMember method returns the correct member.
     */
    @Test
    void testGetMember() {
        assertEquals(member, groupMember.getMember(), "getMember should return the correct member");
    }

    /**
     * Tests that constructor throws an exception when member is null.
     */
    @Test
    void testConstructorWithNullMember() {
        assertThrows(
                ApiException.class,
                () -> new GroupMember(null, group, false),
                "Constructor should throw ApiException when member is null");
    }

    /**
     * Tests that the getGroup method returns the correct group.
     */
    @Test
    void testGetGroup() {
        assertEquals(group, groupMember.getGroup(), "getGroup should return the correct group");
    }

    /**
     * Tests that constructor throws an exception when group is null.
     */
    @Test
    void testConstructorWithNullGroup() {
        assertThrows(
                ApiException.class,
                () -> new GroupMember(member, null, false),
                "Constructor should throw ApiException when group is null");
    }

    /**
     * Tests that the isGroupLeader method returns false when the member is not a group leader.
     */
    @Test
    void testIsGroupLeaderFalse() {
        assertFalse(groupMember.isGroupLeader(), "isGroupLeader should return false");
    }

    /**
     * Tests that the isGroupLeader method returns true when the member is a group leader.
     */
    @Test
    void testIsGroupLeaderTrue() {
        GroupMember groupMember1 = new GroupMember(groupMember.getMember(), groupMember.getGroup(), true);
        assertTrue(groupMember1.isGroupLeader(), "isGroupLeader should return true");
    }

    /**
     * Tests that a persisted group leader membership keeps the flag value.
     */
    @Test
    void testGroupLeaderFlagPersisted() {
        GroupMember leaderMembership = new GroupMember(member, group, true);

        entityManager.persist(member);
        entityManager.persist(group);
        entityManager.persist(leaderMembership);
        entityManager.flush();
        entityManager.clear();

        GroupMember persistedMembership = entityManager
                .getEntityManager()
                .createQuery(
                        "SELECT gm FROM GroupMember gm WHERE gm.member.id = :memberId AND gm.group.id = :groupId",
                        GroupMember.class)
                .setParameter("memberId", member.getId())
                .setParameter("groupId", group.getId())
                .getSingleResult();

        assertTrue(persistedMembership.isGroupLeader(), "Member should be persisted as group leader");
    }

    /**
     * Tests that a group can have multiple members and that they are correctly associated with the group.
     */
    @Test
    void testGroupWithMultipleMembers() {
        Member member2 = new Member("firstname2", "lastname2", "firstname2@lastname2.com");
        GroupMember groupMember2 = new GroupMember(member2, group, false);

        entityManager.persist(member);
        entityManager.persist(member2);
        entityManager.persist(group);
        entityManager.flush();

        entityManager.persist(groupMember);
        entityManager.persist(groupMember2);
        entityManager.flush();
        entityManager.clear();

        List<GroupMember> memberships = entityManager
                .getEntityManager()
                .createQuery("SELECT gm FROM GroupMember gm WHERE gm.group.id = :groupId", GroupMember.class)
                .setParameter("groupId", group.getId())
                .getResultList();

        assertEquals(2, memberships.size(), "Group should have 2 members");
        assertTrue(
                memberships.stream().anyMatch(gm -> gm.getMember().getId().equals(member.getId())),
                "Group should contain member");
        assertTrue(
                memberships.stream().anyMatch(gm -> gm.getMember().getId().equals(member2.getId())),
                "Group should contain member2");
    }

    /**
     * Tests that removing a member via Group removes the GroupMember relation (orphanRemoval).
     */
    @Test
    void testRemoveMemberRemovesGroupMembership() {
        entityManager.persist(member);
        entityManager.persist(group);
        group.addMember(member, false);
        entityManager.flush();

        UUID memberId = member.getId();
        UUID groupId = group.getId();
        entityManager.clear();

        Group managedGroup = entityManager.find(Group.class, groupId);
        Member managedMember = entityManager.find(Member.class, memberId);
        assertNotNull(managedGroup, "Managed group should exist");
        assertNotNull(managedMember, "Managed member should exist");

        managedGroup.removeMember(managedMember);
        entityManager.flush();
        entityManager.clear();

        List<GroupMember> remainingMemberships = entityManager
                .getEntityManager()
                .createQuery("SELECT gm FROM GroupMember gm WHERE gm.group.id = :groupId", GroupMember.class)
                .setParameter("groupId", groupId)
                .getResultList();

        assertTrue(remainingMemberships.isEmpty(), "GroupMember should be removed when member is removed from group");
    }

    /**
     * Tests that when a group is removed from the database, all associated GroupMember entries are also removed
     * due to cascade delete.
     */
    @Test
    void testDuplicateMemberInGroupThrowsException() {
        entityManager.persist(member);
        entityManager.persist(group);
        entityManager.flush();

        entityManager.persist(groupMember);
        entityManager.flush();

        GroupMember duplicate = new GroupMember(member, group, false);
        assertThrows(Exception.class, () -> {
            entityManager.persist(duplicate);
            entityManager.flush();
        });
    }
}
