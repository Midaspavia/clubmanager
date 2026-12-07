package ch.ssgn.clubmanager.backend.repository;

import ch.ssgn.clubmanager.backend.entity.GroupMember;
import ch.ssgn.clubmanager.backend.entity.GroupMemberId;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GroupMemberRepository extends JpaRepository<GroupMember, GroupMemberId> {

    long countByGroup_Id(UUID groupId);

    boolean existsByGroup_IdAndMember_Id(UUID groupId, UUID memberId);

    Optional<GroupMember> findByGroup_IdAndMember_Id(UUID groupId, UUID memberId);
}
