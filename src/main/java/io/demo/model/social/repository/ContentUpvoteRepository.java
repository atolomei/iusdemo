package io.demo.model.social.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.social.entity.ContentUpvote;

@Repository
public interface ContentUpvoteRepository extends CrudRepository<ContentUpvote, Long> {

	/**
	 * Race-free insert (native: JPA callbacks are not executed, so the inherited
	 * audit columns are provided explicitly; state 1 = EDITION).
	 */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "INSERT INTO contentupvote (id, contentid, userid, created, lastmodified, lastmodifieduser, state) "
			+ "VALUES (nextval('sequence_id'), :contentId, :userId, now(), now(), :auditUserId, 1) ON CONFLICT (contentid, userid) DO NOTHING", nativeQuery = true)
	int insertIfAbsent(@Param("contentId") String contentId, @Param("userId") String userId, @Param("auditUserId") long auditUserId);

	boolean existsByContentIdAndUserId(String contentId, String userId);

	long countByContentId(String contentId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentUpvote e where e.contentId = :contentId and e.userId = :userId")
	int deleteOne(@Param("contentId") String contentId, @Param("userId") String userId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentUpvote e where e.contentId = :contentId")
	int deleteAllByContent(@Param("contentId") String contentId);

	/** rows: [contentId, count] */
	@Query("select e.contentId, count(e) from ContentUpvote e where e.contentId in :ids group by e.contentId")
	List<Object[]> countByContentIds(@Param("ids") Collection<String> ids);

	@Query("select e.contentId from ContentUpvote e where e.userId = :userId and e.contentId in :ids")
	List<String> findContentIdsByUser(@Param("userId") String userId, @Param("ids") Collection<String> ids);

	@Query("select e.contentId from ContentUpvote e where e.userId = :userId")
	List<String> findContentIdsByUser(@Param("userId") String userId);

	/** ids of the users that starred the content, oldest first (paged) */
	@Query("select e.userId from ContentUpvote e where e.contentId = :contentId order by e.id")
	List<String> findUserIdsByContent(@Param("contentId") String contentId, org.springframework.data.domain.Pageable page);
	

}
