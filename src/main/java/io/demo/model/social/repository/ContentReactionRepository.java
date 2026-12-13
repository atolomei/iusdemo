package io.demo.model.social.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.social.entity.ContentReaction;

@Repository
public interface ContentReactionRepository extends CrudRepository<ContentReaction, Long> {

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "INSERT INTO contentreaction (id, contentid, userid, emoji, created, lastmodified, lastmodifieduser, state) "
			+ "VALUES (nextval('sequence_id'), :contentId, :userId, :emoji, now(), now(), :auditUserId, 1) ON CONFLICT (contentid, userid, emoji) DO NOTHING", nativeQuery = true)
	int insertIfAbsent(@Param("contentId") String contentId, @Param("userId") String userId, @Param("emoji") String emoji, @Param("auditUserId") long auditUserId);

	boolean existsByContentIdAndUserIdAndEmoji(String contentId, String userId, String emoji);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentReaction e where e.contentId = :contentId and e.userId = :userId and e.emoji = :emoji")
	int deleteOne(@Param("contentId") String contentId, @Param("userId") String userId, @Param("emoji") String emoji);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentReaction e where e.contentId = :contentId")
	int deleteAllByContent(@Param("contentId") String contentId);

	/** rows: [contentId, emoji, count] */
	@Query("select e.contentId, e.emoji, count(e) from ContentReaction e where e.contentId in :ids group by e.contentId, e.emoji")
	List<Object[]> countByContentIds(@Param("ids") Collection<String> ids);

	/** rows: [contentId, emoji] */
	@Query("select e.contentId, e.emoji from ContentReaction e where e.userId = :userId and e.contentId in :ids")
	List<Object[]> findByUser(@Param("userId") String userId, @Param("ids") Collection<String> ids);
}
