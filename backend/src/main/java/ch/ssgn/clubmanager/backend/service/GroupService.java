package ch.ssgn.clubmanager.backend.service;

import ch.ssgn.clubmanager.backend.entity.Event;
import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.Member;
import ch.ssgn.clubmanager.backend.entity.Role;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.exception.ApiException;
import ch.ssgn.clubmanager.backend.exception.ErrorCode;
import ch.ssgn.clubmanager.backend.mapper.GroupMapper;
import ch.ssgn.clubmanager.backend.model.GroupDto;
import ch.ssgn.clubmanager.backend.model.GroupMemberDto;
import ch.ssgn.clubmanager.backend.model.GroupShortDto;
import ch.ssgn.clubmanager.backend.model.GroupTransferRequestDto;
import ch.ssgn.clubmanager.backend.model.SearchGroupsRequestDto;
import ch.ssgn.clubmanager.backend.repository.GroupMemberRepository;
import ch.ssgn.clubmanager.backend.repository.GroupRepository;
import ch.ssgn.clubmanager.backend.repository.GroupSpecification;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Service class for managing Group entities and related operations.
 */
@Service
@Transactional(readOnly = true)
public class GroupService {
    private static final Logger LOGGER = LoggerFactory.getLogger(GroupService.class);
    private static final UUID DEFAULT_GROUP_ID = UUID.fromString("49da6e1b-bc0c-4dfc-b81e-45aed8ef8d43");

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final GroupMapper groupMapper;
    private final MemberService memberService;

    /**
     * Constructor of GroupService
     *
     * @param groupRepository the repository for accessing Group entities
     * @param groupMemberRepository the repository for accessing group memberships
     * @param groupMapper     the mapper for converting between Group entities and DTOs
     * @param memberService   the service for managing Member entities
     */
    public GroupService(
            GroupRepository groupRepository,
            GroupMemberRepository groupMemberRepository,
            GroupMapper groupMapper,
            @Lazy MemberService memberService) {
        this.groupRepository = groupRepository;
        this.groupMemberRepository = groupMemberRepository;
        this.groupMapper = groupMapper;
        this.memberService = memberService;

        LOGGER.debug(
                "GroupService initialized with GroupRepository={} GroupMemberRepository={} "
                        + "GroupMapper={} MemberService={}",
                groupRepository,
                groupMemberRepository,
                groupMapper,
                memberService);
    }

    /**
     * Finds a Group by its ID and returns it as a GroupDto.
     *
     * @param id the UUID of the Group to find
     * @return the GroupDto corresponding to the found Group
     * @throws ApiException if no Group is found with the given ID
     */
    public GroupDto findById(UUID id, UserAccount userAccount) {
        LOGGER.debug("Finding group by ID: {}", id);

        if (userAccount.getRole() == Role.TRAINER) {
            Member member = memberService.findEntityById(userAccount.getId());
            boolean isMemberOfGroup = member.getGroupMemberships().stream()
                    .anyMatch(membership -> membership.getGroup().getId().equals(id));

            if (!isMemberOfGroup) {
                LOGGER.info("User with ID {} is not a member of group with ID {}", userAccount.getId(), id);
                throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
            }
        }

        Group group = groupRepository.findById(id).orElseThrow(() -> new ApiException(ErrorCode.GROUP_NOT_FOUND));

        return groupMapper.toGroupDto(group);
    }

    /**
     * Finds a Group by its ID.
     *
     * @param id the UUID of the Group to find
     * @return the Group with the matching UUID
     * @throws ApiException if no Group is found with the given ID
     */
    public Group findEntityById(UUID id) {
        LOGGER.debug("Finding group by ID: {}", id);

        return groupRepository.findById(id).orElseThrow(() -> {
            LOGGER.info("Group not found with ID: {}", id);
            return new ApiException(ErrorCode.GROUP_NOT_FOUND);
        });
    }

    /**
     * Finds all Groups and returns them as a list of GroupShortDto.
     *
     * @return a list of GroupShortDto representing all groups.
     */
    public List<GroupShortDto> findAll(UserAccount userAccount) {
        LOGGER.debug("Fetching all groups");
        Role userRole = userAccount.getRole();

        Specification<Group> specification =
                switch (userRole) {
                    case Role.ADMIN -> GroupSpecification.allGroupsOrderedByName();
                    case Role.TRAINER -> GroupSpecification.visibleToTrainer(userAccount.getId());
                    default -> throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
                };

        return groupRepository.findAll(specification).stream()
                .map(groupMapper::toGroupShortDto)
                .toList();
    }

    /**
     * Searches the database for groups matching a search string.
     * The search is performed on both the name and short name of the groups, ignoring case.
     *
     * @param searchGroupsRequestDto The search request
     * @return List of GroupShortDto matching the search criteria
     */
    public List<GroupShortDto> searchGroups(SearchGroupsRequestDto searchGroupsRequestDto, UserAccount userAccount) {
        String searchString = searchGroupsRequestDto.getSearchString();
        Role userRole = userAccount.getRole();

        Specification<Group> specification =
                switch (userRole) {
                    case ADMIN -> GroupSpecification.searchGroups(searchString, null);
                    case TRAINER -> GroupSpecification.searchGroups(searchString, userAccount.getId());
                    default -> throw new ApiException(ErrorCode.INSUFFICIENT_PERMISSIONS);
                };

        return groupRepository.findAll(specification).stream()
                .map(groupMapper::toGroupShortDto)
                .toList();
    }

    /**
     * Creates a new Group based on the provided GroupDto and saves it to the database.
     *
     * @param groupDto The GroupDto containing the details of the group to be created
     * @return The created Group entity
     * @throws ApiException if the provided GroupDto is null
     */
    @Transactional
    public GroupDto createGroup(GroupDto groupDto) {
        Group group = groupMapper.toGroup(groupDto);

        List<GroupMemberDto> members = getUniqueMembersFromGroupDto(groupDto);

        // Add the group members to the group entity
        members.forEach(gm -> addMemberToGroup(gm, group));

        Group savedGroup;
        try {
            savedGroup = groupRepository.saveAndFlush(group);
            LOGGER.info("Created new group {} with ID: {}", savedGroup.getShortName(), savedGroup.getId());
        } catch (DataIntegrityViolationException e) {
            LOGGER.warn(
                    "Data integrity violation while creating group with name '{}' and short name '{}"
                            + "'\nException message: {}",
                    groupDto.getName(),
                    groupDto.getShortName(),
                    e.getMessage());

            throw new ApiException(ErrorCode.GROUP_NAME_DUPLICATE);
        }

        return groupMapper.toGroupDto(savedGroup);
    }

    /**
     * Adds a member to an existing group.
     *
     * @param groupId the id of the group
     * @param memberId the id of the member to add
     * @param isGroupLeader whether the member should be added as group leader
     */
    @Transactional
    public void addMemberToGroup(UUID groupId, UUID memberId, boolean isGroupLeader) {
        Group group = findGroupEntityById(groupId);
        Member member = memberService.findEntityById(memberId);

        group.addMember(member, isGroupLeader);

        groupRepository.saveAndFlush(group);
    }

    /**
     * Adds a member to the default group.
     * @param memberId the id of the member to add
     */
    @Transactional
    public void addMemberToDefaultGroup(UUID memberId) {
        this.addMemberToGroup(DEFAULT_GROUP_ID, memberId, false);
    }

    /**
     * Copies members from a source group to a target group without removing them from the source group.
     *
     * @param sourceGroupId the id of the source group
     * @param groupTransferRequestDto request containing member ids and the target group id
     */
    @Transactional
    public void copyMembersToGroup(UUID sourceGroupId, GroupTransferRequestDto groupTransferRequestDto) {
        transferMembersToGroup(sourceGroupId, groupTransferRequestDto, false);
    }

    /**
     * Moves members from a source group to a target group.
     *
     * @param sourceGroupId the id of the source group
     * @param groupTransferRequestDto request containing member ids and the target group id
     */
    @Transactional
    public void moveMembersToGroup(UUID sourceGroupId, GroupTransferRequestDto groupTransferRequestDto) {
        transferMembersToGroup(sourceGroupId, groupTransferRequestDto, true);
    }

    /**
     * Removes a member from an existing group.
     *
     * @param groupId the id of the group
     * @param memberId the id of the member to remove
     */
    @Transactional
    public void removeMemberFromGroup(UUID groupId, UUID memberId) {
        Group group = findGroupEntityById(groupId);
        Member member = memberService.findEntityById(memberId);

        if (!group.removeMember(member)) {
            throw new ApiException(ErrorCode.MEMBERSHIP_NOT_FOUND);
        }

        groupRepository.saveAndFlush(group);
    }

    /**
     * Updates a group
     * @param id the uuid of the group
     * @param groupDto dto containing the info to update
     * @return the updated group
     */
    @Transactional
    public GroupDto updateGroup(UUID id, GroupDto groupDto) {
        Group existing = findEntityById(id);
        groupMapper.updateGroupFromDto(groupDto, existing);
        List<GroupMemberDto> members = getUniqueMembersFromGroupDto(groupDto);

        if (!members.isEmpty()) {
            // Nuke the existing members and add the new ones
            existing.removeAllMembers();
            LOGGER.info("Cleared members from group {}", existing.getShortName());
            members.forEach(gm -> addMemberToGroup(gm, existing));
        }
        groupRepository.saveAndFlush(existing);
        return groupMapper.toGroupDto(existing);
    }

    /**
     * Deletes a group by its ID.
     *
     * @param id the UUID of the group to delete
     */
    @Transactional
    public void deleteById(UUID id) {
        LOGGER.debug("deleteById called with id={}", id);
        Group group = findGroupEntityById(id);

        for (Event event : Set.copyOf(group.getVisibleEvents())) {
            event.removeGroup(group);
        }

        groupRepository.delete(group);
        LOGGER.info("Group deleted with id={}", id);
    }

    /**
     * Adds a groupMember to a group. If the member is already in the group,
     * the duplicate entry is ignored and a warning is logged.
     * @param groupMemberDto the member to add
     * @param group the group to which the member should be added
     */
    private void addMemberToGroup(GroupMemberDto groupMemberDto, Group group) {
        boolean isLeader = Boolean.TRUE.equals(groupMemberDto.getIsGroupLeader());
        Member member = memberService.findEntityById(groupMemberDto.getMemberId());
        group.addMember(member, isLeader);
        LOGGER.info("Added member with ID {} to group {}", member.getId(), group.getShortName());
    }

    /**
     * Extracts a list of unique GroupMemberDto from the provided GroupDto.
     *
     * @param groupDto The GroupDto containing the members to be extracted
     * @return A list of unique GroupMemberDto
     */
    private static List<GroupMemberDto> getUniqueMembersFromGroupDto(GroupDto groupDto) {
        if (groupDto.getMembers() == null) {
            return List.of();
        }

        return groupDto.getMembers().stream().distinct().toList();
    }

    /**
     * Transfers members from a source group to a target group.
     * Depending on {@code removeFromSource}, members are either copied or moved.
     *
     * @param sourceGroupId the id of the source group
     * @param groupTransferRequestDto request containing the target group id and member ids to transfer
     * @param removeFromSource whether the members should be removed from the source group after being added
     */
    private void transferMembersToGroup(
            UUID sourceGroupId, GroupTransferRequestDto groupTransferRequestDto, boolean removeFromSource) {
        List<UUID> memberIds = normalizeMemberIds(groupTransferRequestDto.getMemberIds());
        validateSourceAndTargetGroupIds(sourceGroupId, groupTransferRequestDto.getTargetGroupId());

        Group sourceGroup = findGroupEntityById(sourceGroupId);
        Group targetGroup = findGroupEntityById(groupTransferRequestDto.getTargetGroupId());

        List<GroupMember> sourceMemberships = memberIds.stream()
                .map(memberId -> findMembershipInGroup(sourceGroupId, memberId))
                .toList();

        sourceMemberships.forEach((GroupMember sourceMembership) -> {
            Member member = sourceMembership.getMember();
            targetGroup.addMember(member, sourceMembership.isGroupLeader());

            if (removeFromSource) {
                sourceGroup.removeMember(member);
            }
        });

        groupRepository.saveAndFlush(targetGroup);
        if (removeFromSource) {
            groupRepository.saveAndFlush(sourceGroup);
        }
    }

    /**
     * Ensures that a group transfer targets a different group than the source group.
     *
     * @param sourceGroupId the id of the source group
     * @param targetGroupId the id of the target group
     */
    private static void validateSourceAndTargetGroupIds(UUID sourceGroupId, UUID targetGroupId) {
        if (sourceGroupId == null) {
            throw new ApiException(ErrorCode.SOURCE_GROUP_NULL);
        }
        if (sourceGroupId.equals(targetGroupId)) {
            throw new ApiException(ErrorCode.SOURCE_AND_TARGET_SAME);
        }
    }

    /**
     * Returns the distinct member ids from a transfer request after rejecting null entries.
     *
     * @param memberIds the member ids from the request payload
     * @return distinct member ids in encounter order
     */
    private static List<UUID> normalizeMemberIds(List<UUID> memberIds) {
        if (memberIds.stream().anyMatch(Objects::isNull)) {
            throw new ApiException(ErrorCode.MEMBER_NULL);
        }

        return memberIds.stream().distinct().toList();
    }

    /**
     * Finds the membership for a member inside a specific group.
     *
     * @param groupId the id of the group
     * @param memberId the id of the member
     * @return the matching group membership
     * @throws ApiException if the membership does not exist or the group does not exist
     */
    private GroupMember findMembershipInGroup(UUID groupId, UUID memberId) {
        return groupMemberRepository
                .findByGroup_IdAndMember_Id(groupId, memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.MEMBERSHIP_NOT_FOUND));
    }

    private Group findGroupEntityById(UUID groupId) {
        return groupRepository.findById(groupId).orElseThrow(() -> new ApiException(ErrorCode.GROUP_NOT_FOUND));
    }
}
