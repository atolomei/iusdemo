package io.demo.model.db;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import io.demo.model.Notification;

@Repository
public interface NotificationRepository extends CrudRepository<Notification, Long> {

	/** pending notifications that are due, oldest first (use Pageable of size 1) */
	@Query("select n from Notification n where n.status = 'PENDING' and (n.nextAttemptAt is null or n.nextAttemptAt <= :now) order by n.nextAttemptAt asc nulls first, n.id asc")
	List<Notification> findDue(@Param("now") OffsetDateTime now, Pageable pageable);

	/** earliest scheduled attempt among the pending notifications */
	@Query("select min(n.nextAttemptAt) from Notification n where n.status = 'PENDING'")
	Optional<OffsetDateTime> findNextAttemptAt();

	long countByStatus(String status);
}
