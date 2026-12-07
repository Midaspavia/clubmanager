package ch.ssgn.clubmanager.backend.mapper;

import ch.ssgn.clubmanager.backend.entity.Group;
import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.model.GroupDto;
import ch.ssgn.clubmanager.backend.model.GroupMemberDto;
import ch.ssgn.clubmanager.backend.model.GroupShortDto;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

/**
 * Mapper for converting between Group entities and Group DTOs.
 */
@Mapper(componentModel = "spring")
public interface GroupMapper {

    /**
     * Converts a Group entity to a GroupDto.
     *
     * @param group the Group entity to convert
     * @return the corresponding GroupDto
     */
    @Mapping(target = "members", source = "groupMemberships")
    @Mapping(target = "leader", expression = "java(toLeaderIds(group.getGroupMemberships()))")
    GroupDto toGroupDto(Group group);

    /**
     * Converts a GroupDto to a Group entity.
     *
     * @param groupDto the GroupDto to convert
     * @return the corresponding Group entity
     */
    @Mapping(target = "groupMemberships", ignore = true) // This relation is managed by Group
    @Mapping(target = "visibleEvents", ignore = true) // This relation is managed by Event
    Group toGroup(GroupDto groupDto);

    /**
     * Converts a Group entity to a GroupShortDto.
     *
     * @param group the Group entity to convert
     * @return the corresponding GroupShortDto
     */
    GroupShortDto toGroupShortDto(Group group);

    /**
     * Converts a list of Group entity to a list of GroupShortDto.
     *
     * @param groups list of groups to convert
     * @return the corresponding list of GroupShortDto
     */
    List<GroupShortDto> toGroupShortDtos(List<Group> groups);

    /**
     * Converts a GroupMember entity to a GroupMemberDto.
     *
     * @param groupMember the GroupMember entity to convert
     * @return the corresponding GroupMemberDto
     */
    @Mapping(target = "memberId", source = "member.id")
    @Mapping(target = "firstName", source = "member.firstName")
    @Mapping(target = "lastName", source = "member.lastName")
    @Mapping(target = "email", source = "member.email")
    @Mapping(target = "phone", source = "member.phone")
    @Mapping(target = "birthDate", source = "member.birthDate")
    @Mapping(target = "isGroupLeader", source = "groupLeader")
    GroupMemberDto toGroupMemberDto(GroupMember groupMember);

    /**
     * Converts a list of GroupMember entities to a list of GroupMemberDto.
     *
     * @param groupMembers the list of GroupMember entities to convert
     * @return the corresponding list of GroupMemberDto
     */
    List<GroupMemberDto> toGroupMemberDtos(List<GroupMember> groupMembers);

    /**
     *  Converts a GroupMember entity to a GroupShortDto.
     *
     * @param groupMember the GroupMember entity to convert
     * @return the corresponding GroupShortDto
     */
    @Mapping(target = ".", source = "groupMember.group")
    GroupShortDto toGroupShortDto(GroupMember groupMember);

    /**
     * Updates the values of a group from the source GroupDto, ignoring null values
     * @param source GroupDto containing new data
     * @param target The group to update
     */
    @Mapping(target = "groupMemberships", ignore = true) // This relation is managed by Group
    @Mapping(target = "visibleEvents", ignore = true) // This relation is managed by Event
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    void updateGroupFromDto(GroupDto source, @MappingTarget Group target);

    /**
     * Resolves leader member IDs from a list of group membership entries.
     *
     * @param groupMembers list of membership entries; may be {@code null}
     * @return list of member IDs for valid leader entries; otherwise {@code null}
     */
    default List<UUID> toLeaderIds(List<GroupMember> groupMembers) {
        if (groupMembers == null) {
            return new ArrayList<>();
        }

        return groupMembers.stream()
                .map(this::toLeaderId)
                .filter(Objects::nonNull)
                .toList();
    }

    /**
     * Resolves a single leader member ID from a group membership entry.
     *
     * @param groupMember membership entry; may be {@code null}
     * @return member ID when the entry is valid and marked as leader; otherwise {@code null}
     */
    default UUID toLeaderId(GroupMember groupMember) {
        if (groupMember == null || !groupMember.isGroupLeader() || groupMember.getMember() == null) {
            return null;
        }

        return groupMember.getMember().getId();
    }
}
