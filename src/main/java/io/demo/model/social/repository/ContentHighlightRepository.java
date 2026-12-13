package io.demo.model.social.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.social.entity.ContentHighlight;

@Repository
public interface ContentHighlightRepository extends CrudRepository<ContentHighlight, Long> {

	/** Race-free insert (native: audit columns provided explicitly; state 1 = EDITION). */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query(value = "INSERT INTO contenthighlight (id, contentid, kind, userid, created, lastmodified, lastmodifieduser, state) "
			+ "VALUES (nextval('sequence_id'), :contentId, :kind, :userId, now(), now(), :auditUserId, 1) ON CONFLICT (contentid, kind) DO NOTHING", nativeQuery = true)
	int insertIfAbsent(@Param("contentId") String contentId, @Param("kind") String kind, @Param("userId") String userId,
			@Param("auditUserId") long auditUserId);

	boolean existsByContentIdAndKind(String contentId, String kind);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentHighlight e where e.contentId = :contentId and e.kind = :kind")
	int deleteOne(@Param("contentId") String contentId, @Param("kind") String kind);

	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from ContentHighlight e where e.contentId = :contentId")
	int deleteAllByContent(@Param("contentId") String contentId);

	/** rows: [contentId, kind] */
	@Query("select e.contentId, e.kind from ContentHighlight e where e.contentId in :ids")
	List<Object[]> findByContentIds(@Param("ids") Collection<String> ids);

	/** ids of the contents highlighted by the user */
	@Query("select distinct e.contentId from ContentHighlight e where e.userId = :userId")
	List<String> findContentIdsByUser(@Param("userId") String userId);
}
