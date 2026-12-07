package ch.ssgn.clubmanager.backend.controller;

import ch.ssgn.clubmanager.backend.api.GroupApi;
import ch.ssgn.clubmanager.backend.entity.UserAccount;
import ch.ssgn.clubmanager.backend.model.AddMemberToGroupRequestDto;
import ch.ssgn.clubmanager.backend.model.GroupDto;
import ch.ssgn.clubmanager.backend.model.GroupShortDto;
import ch.ssgn.clubmanager.backend.model.GroupTransferRequestDto;
import ch.ssgn.clubmanager.backend.model.SearchGroupsRequestDto;
import ch.ssgn.clubmanager.backend.security.AuthenticatedUserProvider;
import ch.ssgn.clubmanager.backend.service.GroupService;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.RestController;

/**
 * Controller for Groups endpoints.
 */
@RestController
public class GroupController implements GroupApi {

    private static final Logger LOGGER = LoggerFactory.getLogger(GroupController.class);
    private final GroupService groupService;
    private final AuthenticatedUserProvider authenticatedUserProvider;

    public GroupController(GroupService groupService, AuthenticatedUserProvider authenticatedUserProvider) {
        this.groupService = groupService;
        this.authenticatedUserProvider = authenticatedUserProvider;
    }

    /**
     * Returns a list of all groups.
     * @return List of all groups.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<List<GroupShortDto>> listGroups() {
        LOGGER.info("GET /groups called");
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        List<GroupShortDto> groups = groupService.findAll(userAccount);
        return ResponseEntity.ok(groups);
    }

    /**
     * Returns a requested group by id.
     * @param id Id of group (required)
     * @return The group with given ID.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<GroupDto> getGroup(UUID id) {
        LOGGER.info("GET /groups/{} called", id);
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        GroupDto groupDto = groupService.findById(id, userAccount);
        return ResponseEntity.ok(groupDto);
    }

    /**
     * Search for groups by name or short name.
     * @param searchGroupsRequestDto The search string for finding groups (required)
     * @return List of groups matching the search criteria.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN', 'TRAINER')")
    public ResponseEntity<List<GroupShortDto>> searchGroups(SearchGroupsRequestDto searchGroupsRequestDto) {
        LOGGER.info("POST /groups/search called with search: {}", searchGroupsRequestDto.getSearchString());
        UserAccount userAccount = authenticatedUserProvider.getCurrentUserAccount();

        List<GroupShortDto> foundGroups = groupService.searchGroups(searchGroupsRequestDto, userAccount);
        return ResponseEntity.ok(foundGroups);
    }

    /**
     * Creates a new group.
     * @param groupDto The group to be created (required)
     * @return The created group.
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<GroupDto> createGroup(GroupDto groupDto) {
        LOGGER.info("POST /groups called with group: {}", groupDto.getShortName());
        LOGGER.debug("POST /groups called with group: {}", groupDto);

        GroupDto createdGroup = groupService.createGroup(groupDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdGroup);
    }

    /**
     * Updates an existing group.
     *
     * @param id the id of the group to update
     * @param groupDto the updated group payload
     * @return The updated group
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<GroupDto> updateGroup(UUID id, GroupDto groupDto) {
        LOGGER.info("PATCH /groups/{} called", id);
        LOGGER.debug("PATCH /groups/{} called with payload: {}", id, groupDto);

        GroupDto updatedGroup = groupService.updateGroup(id, groupDto);
        return ResponseEntity.ok(updatedGroup);
    }

    /**
     * Deletes a group by its ID.
     *
     * @param id the id of the group to delete
     * @return HTTP 204 when the group was deleted successfully
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> deleteGroup(UUID id) {
        LOGGER.info("DELETE /groups/{} called", id);
        groupService.deleteById(id);
        return ResponseEntity.noContent().build();
    }

    /**
     * Adds a member to a group.
     *
     * @param id the id of the group
     * @param addMemberToGroupRequestDto request containing the member id
     * @return HTTP 200 when the member was added successfully
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> addMemberToGroup(UUID id, AddMemberToGroupRequestDto addMemberToGroupRequestDto) {
        UUID memberId = addMemberToGroupRequestDto.getMemberId();
        boolean isGroupLeader = addMemberToGroupRequestDto.getIsGroupLeader();
        LOGGER.info(
                "POST /groups/{}/members called with memberId={} and isGroupLeader={}", id, memberId, isGroupLeader);

        groupService.addMemberToGroup(id, memberId, isGroupLeader);
        return ResponseEntity.ok().build();
    }

    /**
     * Copies members from one group to another group.
     *
     * @param id the id of the source group
     * @param groupTransferRequestDto request containing member ids and the target group id
     * @return HTTP 200 when the members were copied successfully
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> copyMembersToGroup(UUID id, GroupTransferRequestDto groupTransferRequestDto) {
        LOGGER.info(
                "POST /groups/{}/copy called with targetGroupId={} and memberCount={}",
                id,
                groupTransferRequestDto.getTargetGroupId(),
                groupTransferRequestDto.getMemberIds().size());

        groupService.copyMembersToGroup(id, groupTransferRequestDto);
        return ResponseEntity.ok().build();
    }

    /**
     * Moves members from one group to another group.
     *
     * @param id the id of the source group
     * @param groupTransferRequestDto request containing member ids and the target group id
     * @return HTTP 200 when the members were moved successfully
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> moveMembersToGroup(UUID id, GroupTransferRequestDto groupTransferRequestDto) {
        LOGGER.info(
                "POST /groups/{}/move called with targetGroupId={} and memberCount={}",
                id,
                groupTransferRequestDto.getTargetGroupId(),
                groupTransferRequestDto.getMemberIds().size());

        groupService.moveMembersToGroup(id, groupTransferRequestDto);
        return ResponseEntity.ok().build();
    }

    /**
     * Removes a member from a group.
     *
     * @param groupId the id of the group
     * @param memberId the id of the member to remove
     * @return HTTP 200 when the member was removed successfully
     */
    @Override
    @PreAuthorize("hasAnyRole('ADMIN')")
    public ResponseEntity<Void> removeMemberFromGroup(UUID groupId, UUID memberId) {
        LOGGER.info("DELETE /groups/{}/members/{} called", groupId, memberId);

        groupService.removeMemberFromGroup(groupId, memberId);
        return ResponseEntity.ok().build();
    }
}
