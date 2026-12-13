package io.demo.model.social.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.social.entity.ContentBookmark;

@Repository
public interface ContentBookmarkRepository extends CrudRepository<ContentBookmark, Long> {

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "INSERT INTO contentbookmark (id, contentid, userid, created, lastmodified, lastmodifieduser, state) "
			+ "VALUES (nextval('sequence_id'), :contentId, :userId, now(), now(), :auditUserId, 1) ON CONFLICT (contentid, userid) DO NOTHING", nativeQuery = true)
	int insertIfAbsent(@Param("contentId") String contentId, @Param("userId") String userId, @Param("auditUserId") long auditUserId);

	boolean existsByContentIdAndUserId(String contentId, String userId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentBookmark e where e.contentId = :contentId and e.userId = :userId")
	int deleteOne(@Param("contentId") String contentId, @Param("userId") String userId);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentBookmark e where e.contentId = :contentId")
	int deleteAllByContent(@Param("contentId") String contentId);

	/** most recent first */
	@Query("select e.contentId from ContentBookmark e where e.userId = :userId order by e.created desc, e.id desc")
	List<String> findContentIdsByUser(@Param("userId") String userId);

	@Query("select e.contentId from ContentBookmark e where e.userId = :userId and e.contentId in :ids")
	List<String> findContentIdsByUser(@Param("userId") String userId, @Param("ids") Collection<String> ids);
}
