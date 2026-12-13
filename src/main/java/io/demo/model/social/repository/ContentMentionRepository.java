package io.demo.model.social.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.social.entity.ContentMention;

@Repository
public interface ContentMentionRepository extends CrudRepository<ContentMention, Long> {

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "INSERT INTO contentmention (id, contentid, mentioneduserid, created, lastmodified, lastmodifieduser, state) "
			+ "VALUES (nextval('sequence_id'), :contentId, :mentionedUserId, now(), now(), :auditUserId, 1) ON CONFLICT (contentid, mentioneduserid) DO NOTHING", nativeQuery = true)
	int insertIfAbsent(@Param("contentId") String contentId, @Param("mentionedUserId") String mentionedUserId, @Param("auditUserId") long auditUserId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentMention e where e.contentId = :contentId and e.mentionedUserId in :userIds")
	int deleteByContentAndUsers(@Param("contentId") String contentId, @Param("userIds") Collection<String> userIds);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentMention e where e.contentId = :contentId")
	int deleteAllByContent(@Param("contentId") String contentId);

	@Query("select e.mentionedUserId from ContentMention e where e.contentId = :contentId order by e.id")
	List<String> findMentionedUserIds(@Param("contentId") String contentId);

	/** most recent first */
	@Query("select e.contentId from ContentMention e where e.mentionedUserId = :userId order by e.created desc, e.id desc")
	List<String> findContentIdsByMentionedUser(@Param("userId") String userId);
}
