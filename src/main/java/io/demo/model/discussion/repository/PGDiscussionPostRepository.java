package io.demo.model.discussion.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.discussion.entity.PGDiscussionPost;

@Repository
public interface PGDiscussionPostRepository extends CrudRepository<PGDiscussionPost, Long> {

	Optional<PGDiscussionPost> findByKbeeid(String kbeeid);

	List<PGDiscussionPost> findByKbeeidIn(Collection<String> kbeeids);

	/** discussions of the groups, latest activity first (ties by kbeeid) */
	@Query("select p from PGDiscussionPost p where p.kind = 'DISCUSSION' and coalesce(p.deleted, false) = false and p.groupId in :groupIds order by p.lastActivityAt desc, p.kbeeid asc")
	List<PGDiscussionPost> findDiscussions(@Param("groupIds") Collection<Long> groupIds);

	/** responses of a discussion, chronological (ties by kbeeid) */
	@Query("select p from PGDiscussionPost p where p.kind = 'RESPONSE' and coalesce(p.deleted, false) = false and p.discussionId = :discussionId order by p.created asc, p.kbeeid asc")
	List<PGDiscussionPost> findResponses(@Param("discussionId") Long discussionId);

	/** rows: [discussionId, count] */
	@Query("select p.discussionId, count(p) from PGDiscussionPost p where p.kind = 'RESPONSE' and coalesce(p.deleted, false) = false and p.discussionId in :ids group by p.discussionId")
	List<Object[]> countResponses(@Param("ids") Collection<Long> discussionIds);

	@Query("select count(p) from PGDiscussionPost p where p.kind = 'RESPONSE' and coalesce(p.deleted, false) = false and p.discussionId = :discussionId")
	long countResponses(@Param("discussionId") Long discussionId);

	/** kbeeid of the discussions where the user (authorId) wrote a response */
	@Query("select distinct d.kbeeid from PGDiscussionPost r, PGDiscussionPost d where r.kind = 'RESPONSE' and coalesce(r.deleted, false) = false and coalesce(d.deleted, false) = false and r.authorId = :authorId and d.id = r.discussionId")
	List<String> findDiscussionKbeeidsRespondedBy(@Param("authorId") Long authorId);
}
