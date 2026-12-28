package io.demo.service;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicReference;

import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import io.demo.Logger;
import io.demo.model.Notification;
import io.demo.model.User;
import io.demo.model.db.service.NotificationDBService;
import io.demo.model.db.service.UserDBService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Database queue of {@link Notification}s (table {@code notification}).
 * <p>
 * Services call {@link #publish(String, Map)} (or a typed helper such as
 * {@link #publishResponse}) inside their own transactions, so the row is
 * committed together with the business operation. A daemon thread polls the next
 * due notification and processes it. When the queue is empty the thread waits on
 * a {@link CompletableFuture} signal (same idea as {@code commitSignals} in
 * Odilon's journal service) which is completed <b>after the publisher's
 * transaction commits</b>, so the worker never wakes up before the row is
 * visible.
 * </p>
 * <p>
 * Failed notifications are retried with exponential backoff:
 * {@code delay = min(retryDelay * 2^(attempt-1), maxDelay)} (+-10% jitter), up to
 * {@code notifications.maxAttempts}; after that the row is kept with status
 * FAILED. A row waiting for its next attempt does not block the others.
 * </p>
 * <p>
 * Supported types: {@link Notification#TYPE_RESPONSE}.
 * </p>
 */
@Service
public class NotificationsService extends BaseService {

	static private Logger logger = Logger.getLogger(NotificationsService.class.getName());

	private static final long MIN_WAIT_MS = 50;
	private static final long ERROR_PAUSE_MS = 5000;

	private final NotificationDBService notificationDBService;
	private final UserDBService userDBService;

	/** completed to wake the worker; replaced by a new future after every wake-up */
	private final AtomicReference<CompletableFuture<Void>> wakeSignal = new AtomicReference<>(new CompletableFuture<>());

	private volatile boolean running = false;
	private Thread workerThread;

	public NotificationsService(Settings settings, NotificationDBService notificationDBService, UserDBService userDBService) {
		super(settings);
		this.notificationDBService = notificationDBService;
		this.userDBService = userDBService;
	}

	/* ------------------------------------------------------------------ */
	/* Publish */
	/* ------------------------------------------------------------------ */

	/**
	 * Publishes a notification as part of the caller's transaction. The worker is
	 * woken up once the transaction commits.
	 */
	public Notification publish(String type, Map<String, String> metadata) {

		Notification n = notificationDBService.publish(type, metadata);

		if (TransactionSynchronizationManager.isSynchronizationActive()) {
			TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
				@Override
				public void afterCommit() {
					wakeUp();
				}
			});
		} else {
			wakeUp();
		}
		return n;
	}

	/**
	 * A user published a response to a discussion created by another user.
	 * 
	 * @param userId               id of the user to notify (author of the discussion)
	 * @param discussionPostId     id of the discussion
	 * @param discussionResponseId id of the response
	 * @param snippet              beginning of the response text
	 * @param timestamp            when the response was published
	 */
	public Notification publishResponse(Long userId, String discussionPostId, String discussionResponseId, String snippet, OffsetDateTime timestamp) {
		Map<String, String> md = new HashMap<>();
		md.put(Notification.KEY_USER_ID, String.valueOf(userId));
		md.put(Notification.KEY_DISCUSSION_POST_ID, discussionPostId);
		md.put(Notification.KEY_DISCUSSION_RESPONSE_ID, discussionResponseId);
		md.put(Notification.KEY_SNIPPET, snippet);
		md.put(Notification.KEY_TIMESTAMP, (timestamp != null ? timestamp : OffsetDateTime.now()).toString());
		return publish(Notification.TYPE_RESPONSE, md);
	}

	/**
	 * A user reported a discussion (or a response) as inappropriate. The group
	 * admins are notified.
	 *
	 * @param discussionResponseId null when the reported item is the discussion
	 */
	public Notification publishReport(Long reporterId, java.util.Collection<Long> adminIds, String discussionPostId, String discussionResponseId, String cause) {
		Map<String, String> md = new HashMap<>();
		md.put(Notification.KEY_REPORTER_ID, String.valueOf(reporterId));
		md.put(Notification.KEY_ADMIN_IDS, adminIds.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining(",")));
		md.put(Notification.KEY_DISCUSSION_POST_ID, discussionPostId);
		if (discussionResponseId != null)
			md.put(Notification.KEY_DISCUSSION_RESPONSE_ID, discussionResponseId);
		md.put(Notification.KEY_CAUSE, cause != null ? cause : "");
		md.put(Notification.KEY_TIMESTAMP, OffsetDateTime.now().toString());
		return publish(Notification.TYPE_REPORT, md);
	}

	/** An admin marked a response as not appropriate: its author is notified. */
	public Notification publishInappropriate(Long userId, String discussionPostId, String discussionResponseId, String cause) {
		Map<String, String> md = new HashMap<>();
		md.put(Notification.KEY_USER_ID, String.valueOf(userId));
		md.put(Notification.KEY_DISCUSSION_POST_ID, discussionPostId);
		md.put(Notification.KEY_DISCUSSION_RESPONSE_ID, discussionResponseId);
		md.put(Notification.KEY_CAUSE, cause != null ? cause : "");
		md.put(Notification.KEY_TIMESTAMP, OffsetDateTime.now().toString());
		return publish(Notification.TYPE_INAPPROPRIATE, md);
	}

	/** resumes the worker if it is waiting */
	public void wakeUp() {
		wakeSignal.get().complete(null);
	}

	/* ------------------------------------------------------------------ */
	/* Worker */
	/* ------------------------------------------------------------------ */

	@PostConstruct
	protected void start() {
		running = true;
		workerThread = new Thread(this::run, "notifications-worker");
		workerThread.setDaemon(true);
		workerThread.start();
		logger.info("NotificationsService worker thread started");
	}

	@PreDestroy
	protected void stop() {
		running = false;
		wakeUp();
		if (workerThread != null)
			workerThread.interrupt();
		logger.info("NotificationsService worker thread stopped");
	}

	private void run() {
		// pending rows left by a previous run are picked up by the first poll
		while (running) {

			// read the signal BEFORE polling: a publish that commits after this point
			// either shows up in the poll or completes this signal, so no wake-up is lost
			CompletableFuture<Void> signal = wakeSignal.get();

			try {
				Optional<Notification> next;
				while (running && (next = notificationDBService.pollDue()).isPresent())
					process(next.get());

				if (!running)
					break;

				try {
					signal.get(computeWaitMs(), TimeUnit.MILLISECONDS);
				} catch (TimeoutException e) {
					// time to check for notifications that are due again
				}
				wakeSignal.compareAndSet(signal, new CompletableFuture<>());

			} catch (InterruptedException e) {
				if (!running)
					break;
				Thread.currentThread().interrupt();
				break;
			} catch (Exception e) {
				logger.error(e, "Error in NotificationsService worker thread");
				pause(ERROR_PAUSE_MS);
			}
		}
	}

	/** how long to wait: until the next scheduled retry, at most the idle sleep */
	private long computeWaitMs() {
		long idleMs = TimeUnit.SECONDS.toMillis(getSettings().getNotificationsIdleSleepSeconds());
		Optional<OffsetDateTime> nextAt = notificationDBService.getNextAttemptAt();
		if (nextAt.isEmpty())
			return idleMs;
		long untilNext = Duration.between(OffsetDateTime.now(), nextAt.get()).toMillis();
		return Math.max(MIN_WAIT_MS, Math.min(untilNext, idleMs));
	}

	private void pause(long ms) {
		try {
			Thread.sleep(ms);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		}
	}

	/* ------------------------------------------------------------------ */
	/* Processing */
	/* ------------------------------------------------------------------ */

	private void process(Notification n) {
		try {
			handle(n);
			notificationDBService.deleteById(n.getId());
		} catch (Exception e) {
			fail(n, e);
		}
	}

	private void handle(Notification n) {
		
		String s=((n.getType()!=null)?(n.getType().trim().toLowerCase() ):"");
	if (Notification.TYPE_RESPONSE.equals(s)) {
			handleResponse(n);
			return; 
		}
		if (Notification.TYPE_REPORT.equals(s)) {
			handleReport(n);
			return;
		}
		if (Notification.TYPE_INAPPROPRIATE.equals(s)) {
			handleInappropriate(n);
			return;
		}
		logger.warn("Unknown notification type, discarded -> " + n);
	}

	private void handleResponse(Notification n) {

		Map<String, String> md = n.getMetadata();
		String userIdStr = md != null ? md.get(Notification.KEY_USER_ID) : null;

		Long userId;
		try {
			userId = Long.valueOf(userIdStr);
		} catch (NumberFormatException e) {
			logger.error("Notification without a valid userid, discarded -> " + n);
			return;
		}

		Optional<User> ouser = userDBService.findById(userId);
		if (ouser.isEmpty()) {
			logger.debug("Notification user not found, discarded -> " + n + " | userid=" + userId);
			return;
		}

		User user = ouser.get();
		if (!user.isResponseNotifications()) {
			logger.debug("User has responseNotifications disabled, notification not sent -> " + n + " | userid=" + userId);
			return;
		}

		sendResponseEmail(user, md);
	}

	/** SIMULATED: one email per group admin */
	private void handleReport(Notification n) {
		Map<String, String> md = n.getMetadata();
		String ids = md != null ? md.get(Notification.KEY_ADMIN_IDS) : null;
		if (ids == null || ids.isBlank()) {
			logger.debug("Report notification without admins, discarded -> " + n);
			return;
		}
		for (String id : ids.split(",")) {
			try {
				Optional<User> admin = userDBService.findById(Long.valueOf(id.trim()));
				logger.debug("[SIMULATED EMAIL] report to=" + admin.map(User::getEmail).orElse("?") + " | adminid=" + id + " | reporterid=" + md.get(Notification.KEY_REPORTER_ID) + " | discussionPostId="
						+ md.get(Notification.KEY_DISCUSSION_POST_ID) + " | discussionResponseId=" + md.get(Notification.KEY_DISCUSSION_RESPONSE_ID) + " | cause=" + md.get(Notification.KEY_CAUSE));
			} catch (NumberFormatException e) {
				logger.error("Invalid admin id in report notification -> " + n + " | " + id);
			}
		}
	}

	/** SIMULATED: email to the author of the response */
	private void handleInappropriate(Notification n) {
		Map<String, String> md = n.getMetadata();
		Long userId;
		try {
			userId = Long.valueOf(md != null ? md.get(Notification.KEY_USER_ID) : null);
		} catch (NumberFormatException e) {
			logger.error("Notification without a valid userid, discarded -> " + n);
			return;
		}
		Optional<User> user = userDBService.findById(userId);
		if (user.isEmpty())
			return;
		logger.debug("[SIMULATED EMAIL] inappropriate response to=" + user.get().getEmail() + " | userid=" + userId + " | discussionPostId=" + md.get(Notification.KEY_DISCUSSION_POST_ID)
				+ " | discussionResponseId=" + md.get(Notification.KEY_DISCUSSION_RESPONSE_ID) + " | cause=" + md.get(Notification.KEY_CAUSE));
	}

	/**
	 * First version: the email is only simulated. Next step: render the email with
	 * an EmailTemplateService (Apache Freemarker) and send it with
	 * {@code EmailService.sendHTML(...)}. An exception thrown here triggers the
	 * retry with exponential backoff.
	 */
	protected void sendResponseEmail(User user, Map<String, String> md) {
		logger.debug("[SIMULATED EMAIL] to=" + user.getEmail() + " | userid=" + md.get(Notification.KEY_USER_ID) + " | discussionPostId=" + md.get(Notification.KEY_DISCUSSION_POST_ID)
				+ " | discussionResponseId=" + md.get(Notification.KEY_DISCUSSION_RESPONSE_ID) + " | snippet=" + md.get(Notification.KEY_SNIPPET) + " | timestamp=" + md.get(Notification.KEY_TIMESTAMP));
	}

	/* ------------------------------------------------------------------ */
	/* Retry with exponential backoff */
	/* ------------------------------------------------------------------ */

	private void fail(Notification n, Exception e) {

		int attemptsMade = n.getAttempts() + 1;
		int maxAttempts = getSettings().getNotificationsMaxAttempts();
		String error = e.getClass().getName() + (e.getMessage() != null ? " | " + e.getMessage() : "");

		OffsetDateTime nextAttemptAt = null;

		if (attemptsMade < maxAttempts) {
			nextAttemptAt = OffsetDateTime.now().plus(backoff(attemptsMade));
			logger.warn("Notification attempt " + attemptsMade + "/" + maxAttempts + " failed, retry at " + nextAttemptAt + " -> " + n + " | " + error);
		} else {
			logger.error("Notification failed after " + attemptsMade + " attempts, marked FAILED -> " + n + " | " + error);
		}

		try {
			notificationDBService.recordFailure(n.getId(), error, nextAttemptAt);
		} catch (Exception ex) {
			logger.error(ex, "Could not record notification failure -> " + n);
		}
	}

	/**
	 * {@code min(retryDelay * 2^(attempt-1), maxDelay)} with +-10% jitter.
	 * 
	 * @param attemptsMade number of failed attempts so far (>= 1)
	 */
	Duration backoff(int attemptsMade) {
		long base = getSettings().getNotificationsRetryDelaySeconds();
		long cap = getSettings().getNotificationsMaxDelaySeconds();
		int exp = Math.min(Math.max(attemptsMade - 1, 0), 30);
		long seconds = Math.min(base * (1L << exp), cap);
		double jitter = 0.9 + ThreadLocalRandom.current().nextDouble() * 0.2;
		return Duration.ofMillis((long) (seconds * 1000 * jitter));
	}
}
