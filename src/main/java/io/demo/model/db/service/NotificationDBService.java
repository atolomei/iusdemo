package io.demo.model.db.service;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.model.Notification;
import io.demo.model.db.NotificationRepository;
import io.demo.service.Settings;
import jakarta.transaction.Transactional;

/**
 * Persistence of the notifications queue. The queue itself (worker thread,
 * retries) is managed by {@link io.demo.service.NotificationsService}.
 */
@Service
public class NotificationDBService extends BaseDBService<Notification, Long> {

	@SuppressWarnings("unused")
	static private Logger logger = Logger.getLogger(NotificationDBService.class.getName());

	public NotificationDBService(CrudRepository<Notification, Long> repository, Settings settings) {
		super(repository, settings);
	}

	/**
	 * Inserts a PENDING notification. Joins the transaction of the caller, so the
	 * row is committed (or rolled back) together with the business operation.
	 */
	@Transactional
	public Notification publish(String type, Map<String, String> metadata) {
		OffsetDateTime now = OffsetDateTime.now();
		Notification n = new Notification();
		n.setType(type);
		n.setStatus(Notification.STATUS_PENDING);
		n.setAttempts(0);
		n.setCreated(now);
		n.setLastModified(now);
		n.setNextAttemptAt(now);
		n.setMetadata(metadata != null ? new HashMap<>(metadata) : new HashMap<>());
		return save(n);
	}

	/** the next PENDING notification that is due, oldest first */
	@Transactional
	public Optional<Notification> pollDue() {
		List<Notification> list = getNotificationRepository().findDue(OffsetDateTime.now(), PageRequest.of(0, 1));
		return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
	}

	/** earliest scheduled attempt among PENDING notifications, if any */
	@Transactional
	public Optional<OffsetDateTime> getNextAttemptAt() {
		return getNotificationRepository().findNextAttemptAt();
	}

	/**
	 * Records a failed attempt: increments {@code attempts} and stores the error.
	 * 
	 * @param nextAttemptAt when to retry, or {@code null} to mark the notification
	 *                      as FAILED (no more attempts)
	 */
	@Transactional
	public void recordFailure(Long id, String error, OffsetDateTime nextAttemptAt) {
		getRepository().findById(id).ifPresent(n -> {
			n.setAttempts(n.getAttempts() + 1);
			n.setLastModified(OffsetDateTime.now());
			n.setLastError(error != null && error.length() > 2000 ? error.substring(0, 2000) : error);
			if (nextAttemptAt == null) {
				n.setStatus(Notification.STATUS_FAILED);
				n.setNextAttemptAt(null);
			} else {
				n.setNextAttemptAt(nextAttemptAt);
			}
			getRepository().save(n);
		});
	}

	@Transactional
	public long countPending() {
		return getNotificationRepository().countByStatus(Notification.STATUS_PENDING);
	}

	@Transactional
	public long countFailed() {
		return getNotificationRepository().countByStatus(Notification.STATUS_FAILED);
	}

	private NotificationRepository getNotificationRepository() {
		return (NotificationRepository) getRepository();
	}

	@Override
	public String toJSON() {
		return null;
	}

	@Override
	protected Class<Notification> getEntityClass() {
		return Notification.class;
	}
}
