package ch.ssgn.clubmanager.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.mapper.GroupMapper;
import ch.ssgn.clubmanager.backend.model.GroupDto;
import ch.ssgn.clubmanager.backend.model.GroupMemberDto;
import ch.ssgn.clubmanager.backend.model.GroupTransferRequestDto;
import ch.ssgn.clubmanager.backend.repository.GroupMemberRepository;
import ch.ssgn.clubmanager.backend.repository.GroupRepository;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.util.ReflectionTestUtils;

@ExtendWith(MockitoExtension.class)
class GroupServiceTest {

    private static final UUID GROUP_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID MEMBER_ID = UUID.fromString("00000000-0000-0000-0000-000000000002");
    private static final UUID TARGET_GROUP_ID = UUID.fromString("00000000-0000-0000-0000-000000000003");

    @Mock
    private GroupRepository groupRepository;

    @Mock
    private GroupMemberRepository groupMemberRepository;

    @Mock
    private GroupMapper groupMapper;

    @Mock
    private MemberService memberService;

    private GroupDto groupDto;

    private GroupService groupService;

    @BeforeEach
    void setUp() {
        groupService = new GroupService(groupRepository, groupMemberRepository, groupMapper, memberService);
        groupDto = new GroupDto();
        groupDto.name("Test Group")
                .shortName("TST")
                .description("This is a test group.")
                .color("#FF0000");

        GroupMemberDto groupMemberDto = new GroupMemberDto();
        groupMemberDto.setMemberId(MEMBER_ID);
        groupMemberDto.setIsGroupLeader(true);

        groupDto.addMembersItem(groupMemberDto);
    }

    @Test
    void findById_failsOnNull() {
        UserAccount userAccountAdmin = new UserAccount("admin@test.com");
        userAccountAdmin.setRole(Role.ADMIN);
        ApiException ex = assertThrows(ApiException.class, () -> groupService.findById(null, userAccountAdmin));
        assertEquals(ErrorCode.GROUP_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void findById_failsOnInexistentGroup() {
        UserAccount userAccountAdmin = new UserAccount("admin@test.com");
        userAccountAdmin.setRole(Role.ADMIN);
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());
        ApiException ex = assertThrows(ApiException.class, () -> groupService.findById(GROUP_ID, userAccountAdmin));
        assertEquals(ErrorCode.GROUP_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void createGroup_returnsMappedDto_whenGroupHasNoMembers() {
        GroupDto request = new GroupDto()
                .name("No Members")
                .shortName("NOM")
                .description("group without members")
                .color("#00FF00");

        Group groupEntity = new Group("No Members", "group without members", "NOM");
        GroupDto mappedResult = new GroupDto().name("No Members").shortName("NOM");

        when(groupMapper.toGroup(request)).thenReturn(groupEntity);
        when(groupRepository.saveAndFlush(groupEntity)).thenReturn(groupEntity);
        when(groupMapper.toGroupDto(groupEntity)).thenReturn(mappedResult);

        GroupDto result = groupService.createGroup(request);

        assertSame(mappedResult, result);
        verifyNoInteractions(memberService);
    }

    @Test
    void createGroup_addsUniqueMembersAndMapsResult() {
        GroupMemberDto duplicateReference = groupDto.getMembers().getFirst();
        groupDto.addMembersItem(duplicateReference);

        Group savedGroup = spy(new Group("Test Group", "This is a test group.", "TST"));
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        GroupDto mappedResult = new GroupDto().name("Test Group").shortName("TST");

        when(groupMapper.toGroup(groupDto)).thenReturn(savedGroup);
        when(groupRepository.saveAndFlush(savedGroup)).thenReturn(savedGroup);
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);
        when(groupMapper.toGroupDto(savedGroup)).thenReturn(mappedResult);

        GroupDto result = groupService.createGroup(groupDto);

        assertSame(mappedResult, result);
        verify(memberService, times(1)).findEntityById(MEMBER_ID);
        verify(savedGroup, times(1)).addMember(member, true);
    }

    @Test
    void createGroup_throwsConflict_whenGroupAlreadyExists() {
        Group groupEntity = new Group("Test Group", "This is a test group.", "TST");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        when(groupMapper.toGroup(groupDto)).thenReturn(groupEntity);
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);
        when(groupRepository.saveAndFlush(any(Group.class)))
                .thenThrow(new DataIntegrityViolationException("duplicate"));

        ApiException ex = assertThrows(ApiException.class, () -> groupService.createGroup(groupDto));

        assertEquals(ErrorCode.GROUP_NAME_DUPLICATE, ex.getErrorCode());
        verify(groupMapper, never()).toGroupDto(any(Group.class));
    }

    @Test
    void createGroup_propagatesMemberLookupFailure() {
        Group savedGroup = spy(new Group("Test Group", "This is a test group.", "TST"));
        when(groupMapper.toGroup(groupDto)).thenReturn(savedGroup);
        when(memberService.findEntityById(MEMBER_ID)).thenThrow(new ApiException(ErrorCode.MEMBER_NOT_FOUND));

        assertThrows(ApiException.class, () -> groupService.createGroup(groupDto));

        verify(groupMapper, never()).toGroupDto(any(Group.class));
    }

    @Test
    void addMemberToGroup_addsMemberAndPersistsGroup() {
        Group group = new Group("Test Group", "This is a test group.", "TST");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);
        when(groupRepository.saveAndFlush(group)).thenReturn(group);

        groupService.addMemberToGroup(GROUP_ID, MEMBER_ID, true);

        assertEquals(1, group.getGroupMemberships().size());
        assertEquals(member, group.getGroupMemberships().getFirst().getMember());
        assertEquals(true, group.getGroupMemberships().getFirst().isGroupLeader());
        verify(groupRepository).saveAndFlush(group);
    }

    @Test
    void addMemberToGroup_updatesLeaderFlag_whenMemberAlreadyAssigned() {
        Group group = new Group("Test Group", "This is a test group.", "TST");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        group.addMember(member, false);

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);
        when(groupRepository.saveAndFlush(group)).thenReturn(group);

        groupService.addMemberToGroup(GROUP_ID, MEMBER_ID, true);

        assertEquals(1, group.getGroupMemberships().size());
        assertTrue(group.getGroupMemberships().getFirst().isGroupLeader());
        verify(groupRepository).saveAndFlush(group);
    }

    @Test
    void copyMembersToGroup_copiesMembersAndPreservesLeaderFlag() {
        Group sourceGroup = new Group("Source Group", "Source description", "SRC");
        Group targetGroup = new Group("Target Group", "Target description", "TRG");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);
        sourceGroup.addMember(member, true);
        var sourceMembership = sourceGroup.getGroupMemberships().getFirst();

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(sourceGroup));
        when(groupRepository.findById(TARGET_GROUP_ID)).thenReturn(Optional.of(targetGroup));
        when(groupMemberRepository.findByGroup_IdAndMember_Id(GROUP_ID, MEMBER_ID))
                .thenReturn(Optional.of(sourceMembership));
        when(groupRepository.saveAndFlush(targetGroup)).thenReturn(targetGroup);

        groupService.copyMembersToGroup(GROUP_ID, createTransferRequest(TARGET_GROUP_ID, List.of(MEMBER_ID)));

        assertEquals(1, sourceGroup.getGroupMemberships().size());
        assertEquals(1, targetGroup.getGroupMemberships().size());
        assertSame(member, targetGroup.getGroupMemberships().getFirst().getMember());
        assertTrue(targetGroup.getGroupMemberships().getFirst().isGroupLeader());
        verify(groupRepository).saveAndFlush(targetGroup);
        verify(groupRepository, never()).saveAndFlush(sourceGroup);
    }

    @Test
    void copyMembersToGroup_throwsNotFound_whenMembershipDoesNotExist() {
        Group sourceGroup = new Group("Source Group", "Source description", "SRC");
        Group targetGroup = new Group("Target Group", "Target description", "TRG");

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(sourceGroup));
        when(groupRepository.findById(TARGET_GROUP_ID)).thenReturn(Optional.of(targetGroup));
        when(groupMemberRepository.findByGroup_IdAndMember_Id(GROUP_ID, MEMBER_ID))
                .thenReturn(Optional.empty());

        ApiException ex = assertThrows(
                ApiException.class,
                () -> groupService.copyMembersToGroup(
                        GROUP_ID, createTransferRequest(TARGET_GROUP_ID, List.of(MEMBER_ID))));
        assertEquals(ErrorCode.MEMBERSHIP_NOT_FOUND, ex.getErrorCode());
        verify(groupRepository, never()).saveAndFlush(targetGroup);
    }

    @Test
    void moveMembersToGroup_movesMembersAndPreservesLeaderFlag() {
        Group sourceGroup = new Group("Source Group", "Source description", "SRC");
        Group targetGroup = new Group("Target Group", "Target description", "TRG");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        ReflectionTestUtils.setField(member, "id", MEMBER_ID);
        sourceGroup.addMember(member, false);
        var sourceMembership = sourceGroup.getGroupMemberships().getFirst();

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(sourceGroup));
        when(groupRepository.findById(TARGET_GROUP_ID)).thenReturn(Optional.of(targetGroup));
        when(groupMemberRepository.findByGroup_IdAndMember_Id(GROUP_ID, MEMBER_ID))
                .thenReturn(Optional.of(sourceMembership));
        when(groupRepository.saveAndFlush(targetGroup)).thenReturn(targetGroup);
        when(groupRepository.saveAndFlush(sourceGroup)).thenReturn(sourceGroup);

        groupService.moveMembersToGroup(GROUP_ID, createTransferRequest(TARGET_GROUP_ID, List.of(MEMBER_ID)));

        assertEquals(0, sourceGroup.getGroupMemberships().size());
        assertEquals(1, targetGroup.getGroupMemberships().size());
        assertSame(member, targetGroup.getGroupMemberships().getFirst().getMember());
        assertFalse(targetGroup.getGroupMemberships().getFirst().isGroupLeader());
        verify(groupRepository).saveAndFlush(targetGroup);
        verify(groupRepository).saveAndFlush(sourceGroup);
    }

    @Test
    void moveMembersToGroup_throwsBadRequest_whenSourceAndTargetGroupAreEqual() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> groupService.moveMembersToGroup(GROUP_ID, createTransferRequest(GROUP_ID, List.of(MEMBER_ID))));
        assertEquals(ErrorCode.SOURCE_AND_TARGET_SAME, ex.getErrorCode());
        verifyNoInteractions(groupRepository, groupMemberRepository);
    }

    @Test
    void copyMembersToGroup_throwsBadRequest_whenMemberIdsContainNull() {
        ApiException ex = assertThrows(
                ApiException.class,
                () -> groupService.copyMembersToGroup(
                        GROUP_ID, createTransferRequest(TARGET_GROUP_ID, Arrays.asList(MEMBER_ID, null))));
        assertEquals(ErrorCode.MEMBER_NULL, ex.getErrorCode());
        verifyNoInteractions(groupRepository, groupMemberRepository);
    }

    @Test
    void removeMemberFromGroup_removesMemberAndPersistsGroup() {
        Group group = new Group("Test Group", "This is a test group.", "TST");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        group.addMember(member, true);

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);
        when(groupRepository.saveAndFlush(group)).thenReturn(group);

        groupService.removeMemberFromGroup(GROUP_ID, MEMBER_ID);

        assertEquals(0, group.getGroupMemberships().size());
        verify(groupRepository).saveAndFlush(group);
    }

    @Test
    void removeMemberFromGroup_throwsNotFound_whenMembershipDoesNotExist() {
        Group group = new Group("Test Group", "This is a test group.", "TST");
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);

        ApiException ex =
                assertThrows(ApiException.class, () -> groupService.removeMemberFromGroup(GROUP_ID, MEMBER_ID));
        assertEquals(ErrorCode.MEMBERSHIP_NOT_FOUND, ex.getErrorCode());
        verify(groupRepository, never()).saveAndFlush(any(Group.class));
    }

    @Test
    void deleteById_deletesExistingGroup() {
        Group group = new Group("Test Group", "Description", "TST");
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(group));

        groupService.deleteById(GROUP_ID);

        verify(groupRepository).delete(group);
    }

    @Test
    void deleteById_throwsNotFound_whenGroupDoesNotExist() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());

        ApiException ex = assertThrows(ApiException.class, () -> groupService.deleteById(GROUP_ID));
        assertEquals(ErrorCode.GROUP_NOT_FOUND, ex.getErrorCode());
        verify(groupRepository, never()).delete(any(Group.class));
        verify(groupRepository, never()).flush();
    }

    @Test
    void updateGroup_failsOnNullId() {
        ApiException ex = assertThrows(ApiException.class, () -> groupService.updateGroup(null, groupDto));
        assertEquals(ErrorCode.GROUP_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateGroup_failsOnNullGroupDto() {
        ApiException ex = assertThrows(ApiException.class, () -> groupService.updateGroup(GROUP_ID, null));
        assertEquals(ErrorCode.GROUP_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateGroup_failsOnNonExistentGroup() {
        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.empty());
        assertThrows(ApiException.class, () -> groupService.updateGroup(GROUP_ID, groupDto));
    }

    @Test
    void updateGroup_returnsMappedDto_whenGroupHasNoMembers() {
        GroupDto updateRequest = new GroupDto()
                .name("Updated Group")
                .shortName("UPD")
                .description("Updated description")
                .color("#00FF00");

        Group existingGroup = spy(new Group("Test Group", "This is a test group.", "TST"));
        GroupDto mappedResult = new GroupDto().name("Updated Group").shortName("UPD");

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(existingGroup));
        when(groupRepository.saveAndFlush(existingGroup)).thenReturn(existingGroup);
        when(groupMapper.toGroupDto(existingGroup)).thenReturn(mappedResult);

        GroupDto result = groupService.updateGroup(GROUP_ID, updateRequest);

        assertSame(mappedResult, result);
        verify(existingGroup, never()).removeAllMembers();
        verify(groupMapper, times(1)).updateGroupFromDto(updateRequest, existingGroup);
    }

    @Test
    void updateGroup_replacesMembers_andMapsResult() {
        Group existingGroup = spy(new Group("Test Group", "This is a test group.", "TST"));
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        GroupDto mappedResult = new GroupDto().name("Test Group").shortName("TST");

        when(groupRepository.findById(GROUP_ID)).thenReturn(Optional.of(existingGroup));
        when(groupRepository.saveAndFlush(existingGroup)).thenReturn(existingGroup);
        when(memberService.findEntityById(MEMBER_ID)).thenReturn(member);
        when(groupMapper.toGroupDto(existingGroup)).thenReturn(mappedResult);

        GroupDto result = groupService.updateGroup(GROUP_ID, groupDto);

        assertSame(mappedResult, result);
        verify(existingGroup, times(1)).removeAllMembers();
        verify(existingGroup, times(1)).addMember(member, true);
    }

    @Test
    void updateGroup_ignoresDuplicateMembers() {
        GroupDto updateRequest = new GroupDto()
                .name("Updated Group")
                .shortName("UPD")
                .description("Updated description")
                .color("#00FF00");

        UUID memberId = UUID.randomUUID();

        GroupMemberDto groupMemberDto = new GroupMemberDto();
        groupMemberDto.setMemberId(memberId);
        groupMemberDto.setIsGroupLeader(true);

        updateRequest.addMembersItem(groupMemberDto);
        updateRequest.addMembersItem(groupMemberDto); // Add duplicate

        Group existingGroup = spy(new Group("Test Group", "This is a test group.", "TST"));
        Member member = new Member("Anna", "Leader", "anna.leader@example.com");
        GroupDto mappedResult = new GroupDto().name("Updated Group").shortName("UPD");

        when(groupRepository.findById(memberId)).thenReturn(Optional.of(existingGroup));
        when(groupRepository.saveAndFlush(existingGroup)).thenReturn(existingGroup);
        when(memberService.findEntityById(memberId)).thenReturn(member);
        when(groupMapper.toGroupDto(existingGroup)).thenReturn(mappedResult);

        GroupDto result = groupService.updateGroup(memberId, updateRequest);

        assertSame(mappedResult, result);
        verify(existingGroup, times(1)).removeAllMembers();
        verify(memberService, times(1)).findEntityById(memberId);
        verify(existingGroup, times(1)).addMember(member, true);
    }

    @Test
    void testFindById() {
        assertThrows(ApiException.class, () -> groupService.findEntityById(null));
    }

    private static GroupTransferRequestDto createTransferRequest(UUID targetGroupId, List<UUID> memberIds) {
        GroupTransferRequestDto request = new GroupTransferRequestDto();
        request.setTargetGroupId(targetGroupId);
        request.setMemberIds(memberIds);
        return request;
    }
}
