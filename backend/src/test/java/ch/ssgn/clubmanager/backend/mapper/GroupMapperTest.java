package ch.ssgn.clubmanager.backend.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.model.GroupDto;
import ch.ssgn.clubmanager.backend.model.GroupMemberDto;
import ch.ssgn.clubmanager.backend.model.GroupShortDto;
import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GroupMapperTest {

    private final GroupMapper groupMapper = new GroupMapperImpl();

    private Member testMember1;
    private Member testMember2;
    private Group testGroup;
    private Group testGroup2;

    @BeforeEach
    void setUp() throws NoSuchFieldException, IllegalAccessException {
        testMember1 = createMember("John", "Doe", "john.doe@test.com", UUID.randomUUID());
        testMember2 = createMember("Jane", "Smith", "jane.smith@test.com", UUID.randomUUID());
        testGroup = new Group("Test Group", "This is a test group", "TG");
        testGroup2 = new Group("Test Group 2", "This is a test group", "TG2");
        testGroup.setColor("#FF5733");
        testGroup2.setColor("#FF5734");
    }

    private static void setId(Member member, UUID id) throws NoSuchFieldException, IllegalAccessException {
        Field idField = Member.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(member, id);
    }

    private static void assertGroupMemberDto(GroupMember groupMember, GroupMemberDto memberDto) {
        Member member = groupMember.getMember();
        assertEquals(member.getId(), memberDto.getMemberId(), "Expected member ID to be mapped correctly");
        assertEquals(member.getFirstName(), memberDto.getFirstName(), "Expected first name to be mapped correctly");
        assertEquals(member.getLastName(), memberDto.getLastName(), "Expected last name to be mapped correctly");
        assertEquals(member.getEmail(), memberDto.getEmail(), "Expected email to be mapped correctly");
        assertEquals(member.getPhone(), memberDto.getPhone(), "Expected phone to be mapped correctly");
        assertEquals(member.getBirthDate(), memberDto.getBirthDate(), "Expected birth date to be mapped correctly");
        assertEquals(
                groupMember.isGroupLeader(),
                memberDto.getIsGroupLeader(),
                "Expected isGroupLeader to be mapped correctly");
    }

    private static Member createMember(String firstName, String lastName, String email, UUID id)
            throws NoSuchFieldException, IllegalAccessException {
        Member member = new Member(firstName, lastName, email);
        setId(member, id);
        member.setBirthDate(LocalDate.of(1990, 5, 20));
        member.setJoinDate(LocalDate.of(2020, 1, 1));
        member.setAHV("756.9217.0769.85");
        member.setStreet("Bahnhofstrasse 1");
        member.setCity("Zurich");
        member.setPostcode("8000");
        member.setCountry("CHE");
        member.setPhone("+41 44 123 45 67");
        return member;
    }

    @Test
    void toGroup_mapAllFields() {
        GroupDto groupDto = new GroupDto();
        groupDto.setName("Test Group");
        groupDto.setDescription("This is a test group");
        groupDto.setShortName("TG");
        groupDto.setColor("#FF5733");

        Group group = groupMapper.toGroup(groupDto);

        assertEquals(groupDto.getName(), group.getName(), "Expected name to be mapped correctly");
        assertEquals(groupDto.getDescription(), group.getDescription(), "Expected description to be mapped correctly");
        assertEquals(groupDto.getShortName(), group.getShortName(), "Expected short name to be mapped correctly");
        assertEquals(groupDto.getColor(), group.getColor(), "Expected color to be mapped correctly");
    }

    @Test
    void toGroupShortDto_mapAllFields() {
        GroupShortDto groupShortDto = groupMapper.toGroupShortDto(testGroup);

        assertEquals(testGroup.getName(), groupShortDto.getName(), "Expected name to be mapped correctly");
        assertEquals(testGroup.getColor(), groupShortDto.getColor(), "Expected color to be mapped correctly");
        assertEquals(testGroup.getId(), groupShortDto.getId(), "Expected id to be mapped correctly");
        assertEquals(
                testGroup.getShortName(), groupShortDto.getShortName(), "Expected short name to be mapped correctly");
    }

    @Test
    void toGroupShortDtos_mapList() {
        List<Group> testGroups = List.of(testGroup, testGroup2);

        List<GroupShortDto> groupShortDtos = groupMapper.toGroupShortDtos(testGroups);

        for (int i = 0; i < testGroups.size(); i++) {
            assertEquals(
                    testGroups.get(i).getName(),
                    groupShortDtos.get(i).getName(),
                    "Expected name to be mapped correctly");
            assertEquals(
                    testGroups.get(i).getColor(),
                    groupShortDtos.get(i).getColor(),
                    "Expected color to be mapped correctly");
            assertEquals(
                    testGroups.get(i).getId(), groupShortDtos.get(i).getId(), "Expected id to be mapped correctly");
            assertEquals(
                    testGroups.get(i).getShortName(),
                    groupShortDtos.get(i).getShortName(),
                    "Expected short name to be mapped correctly");
        }
    }

    @Test
    void toGroupMemberDto_mapAllFields() {
        GroupMember groupMember = new GroupMember(testMember1, testGroup, true);

        GroupMemberDto memberDto = groupMapper.toGroupMemberDto(groupMember);

        assertGroupMemberDto(groupMember, memberDto);
    }

    @Test
    void toGroupMemberDtos_mapList() {
        GroupMember gm1 = new GroupMember(testMember1, testGroup, true);
        GroupMember gm2 = new GroupMember(testMember2, testGroup, false);

        List<GroupMemberDto> memberDtos = groupMapper.toGroupMemberDtos(List.of(gm1, gm2));

        assertEquals(2, memberDtos.size(), "Expected list size to match");
        assertEquals(testMember1.getId(), memberDtos.get(0).getMemberId());
        assertEquals(testMember2.getId(), memberDtos.get(1).getMemberId());
    }

    @Test
    void toGroupDto_mapAllFields() {
        testGroup.addMember(testMember1, true);
        testGroup.addMember(testMember2, false);

        GroupDto groupDto = groupMapper.toGroupDto(testGroup);

        assertEquals(testGroup.getName(), groupDto.getName(), "Expected name to be mapped correctly");
        assertEquals(
                testGroup.getDescription(), groupDto.getDescription(), "Expected description to be mapped correctly");
        assertEquals(testGroup.getShortName(), groupDto.getShortName(), "Expected short name to be mapped correctly");
        assertEquals(testGroup.getColor(), groupDto.getColor(), "Expected color to be mapped correctly");

        assertEquals(
                testGroup.getGroupMemberships().size(),
                groupDto.getMembers().size(),
                "Expected members list size to match");
        for (int i = 0; i < testGroup.getGroupMemberships().size(); i++) {
            assertGroupMemberDto(
                    testGroup.getGroupMemberships().get(i),
                    groupDto.getMembers().get(i));
        }
        List<UUID> expectedLeaderIds = testGroup.getGroupMemberships().stream()
                .filter(GroupMember::isGroupLeader)
                .map(groupMember -> groupMember.getMember().getId())
                .toList();
        assertEquals(expectedLeaderIds, groupDto.getLeader(), "Expected leader IDs to match mapped group leaders");
    }

    @Test
    void toLeaderIds_returnsEmptyList_whenInputIsNull() {
        List<UUID> leaderIds = groupMapper.toLeaderIds(null);
        assertEquals(0, leaderIds.size(), "Expected toLeaderIds to return an empty list when input is null");
    }

    @Test
    void toLeaderIds_returnsEmptyList_whenNoLeaders() {
        List<UUID> leaderIds = groupMapper.toLeaderIds(testGroup.getGroupMemberships());
        assertEquals(0, leaderIds.size(), "Expected toLeaderIds to return an empty list when there are no leaders");
    }

    @Test
    void toLeaderIds_returnsLeaderIds_whenLeadersPresent() {
        testGroup.addMember(testMember1, true);
        testGroup.addMember(testMember2, false);

        List<UUID> leaderIds = groupMapper.toLeaderIds(testGroup.getGroupMemberships());
        assertEquals(
                1,
                leaderIds.size(),
                "Expected toLeaderIds to return a list with one leader ID when one leader is present");
        assertEquals(testMember1.getId(), leaderIds.getFirst(), "Expected toLeaderIds to return the correct leader ID");
    }

    @Test
    void toLeaderId_returnsNull_whenInputIsNull() {
        UUID leaderId = groupMapper.toLeaderId(null);
        assertNull(leaderId, "Expected toLeaderId to return null when input is null");
    }

    @Test
    void toLeaderId_returnsNull_whenNotLeader() {
        GroupMember groupMember = new GroupMember(testMember1, testGroup, false);

        UUID leaderId = groupMapper.toLeaderId(groupMember);
        assertNull(leaderId, "Expected toLeaderId to return null when the group member is not a leader");
    }

    @Test
    void toLeaderId_returnsLeaderId_whenValidLeader() {
        GroupMember groupMember = new GroupMember(testMember1, testGroup, true);

        UUID leaderId = groupMapper.toLeaderId(groupMember);
        assertEquals(
                testMember1.getId(),
                leaderId,
                "Expected toLeaderId to return the correct leader ID when the group member is a valid leader");
    }

    @Test
    void toGroupDto_mapMembersAndLeaders() {
        testGroup.addMember(testMember1, true);
        testGroup.addMember(testMember2, false);

        GroupDto groupDto = groupMapper.toGroupDto(testGroup);

        assertEquals(2, groupDto.getMembers().size(), "Expected 2 members in GroupDto");
        assertEquals(testMember1.getId(), groupDto.getLeader().getFirst(), "Expected leader to be the leader");

        // Since the order of members in the list is not guaranteed, we check that both member IDs are present
        UUID id1 = groupDto.getMembers().getFirst().getMemberId();
        UUID id2 = groupDto.getMembers().getLast().getMemberId();
        assertThat(id1).isIn(testMember1.getId(), testMember2.getId(), "Expected member ID not found");
        assertThat(id2).isIn(testMember1.getId(), testMember2.getId(), "Expected member ID not found");

        assertEquals(1, groupDto.getLeader().size(), "Expected 1 leader in GroupDto");
    }

    @Test
    void toGroupShortDto_mapFromGroupMember() {
        GroupMember groupMember = new GroupMember(testMember1, testGroup, true);

        GroupShortDto groupShortDto = groupMapper.toGroupShortDto(groupMember);

        assertEquals(testGroup.getName(), groupShortDto.getName(), "Expected name to be mapped correctly");
        assertEquals(testGroup.getColor(), groupShortDto.getColor(), "Expected color to be mapped correctly");
        assertEquals(testGroup.getId(), groupShortDto.getId(), "Expected id to be mapped correctly");
        assertEquals(
                testGroup.getShortName(), groupShortDto.getShortName(), "Expected short name to be mapped correctly");
    }

    @Test
    void toLeaderId_returnsNull_whenLeaderButMemberIsNull() {
        GroupMember groupMember = new GroupMember(testMember1, testGroup, true);
        try {
            Field memberField = GroupMember.class.getDeclaredField("member");
            memberField.setAccessible(true);
            memberField.set(groupMember, null);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            throw new RuntimeException(e);
        }
        UUID leaderId = groupMapper.toLeaderId(groupMember);
        assertNull(leaderId, "Expected toLeaderId to return null when group member is a leader but has no member");
    }
}
