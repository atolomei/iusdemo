package io.demo.model.discussion.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.discussion.entity.PGDiscussionGroupMember;

@Repository
public interface PGDiscussionGroupMemberRepository extends CrudRepository<PGDiscussionGroupMember, Long> {

	List<PGDiscussionGroupMember> findByGroupIdIn(Collection<Long> groupIds);

	List<PGDiscussionGroupMember> findByUserId(Long userId);

	Optional<PGDiscussionGroupMember> findByGroupIdAndUserId(Long groupId, Long userId);

	@Query("select count(m) from PGDiscussionGroupMember m where m.groupId = :groupId and m.admin = true")
	long countAdmins(@Param("groupId") Long groupId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from PGDiscussionGroupMember m where m.groupId = :groupId and m.userId = :userId")
	int deleteMember(@Param("groupId") Long groupId, @Param("userId") Long userId);
}
