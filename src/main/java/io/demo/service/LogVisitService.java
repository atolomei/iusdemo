package io.demo.service;

import java.time.OffsetDateTime;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.model.Stat;
import io.demo.model.db.service.StatDBService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Asynchronous service for logging page visits.
 * <p>
 * Stats are placed into an unbounded in-memory queue and persisted by a
 * background worker thread. This decouples the HTTP request thread from the
 * database write, accepting the small risk of losing queued events if the JVM
 * crashes.
 * </p>
 * <p>
 * The queue grows dynamically — no events are ever dropped. A warning is logged
 * every {@link #WARN_THRESHOLD} entries so backpressure issues can be detected.
 * </p>
 * <p>
 * Users are referenced by id only, the {@code User} entity is resolved as a
 * reference when the stat is persisted.
 * </p>
 */
@Service
public class LogVisitService extends BaseService {

	static private Logger logger = Logger.getLogger(LogVisitService.class.getName());

	private static final int WARN_THRESHOLD = 10000;
	private static final long POLL_SLEEP_MS = 1000;

	private record Entry(Stat stat, Long userId) {
	}

	private final StatDBService statDBService;
	private final ConcurrentLinkedQueue<Entry> queue = new ConcurrentLinkedQueue<>();
	private final AtomicInteger size = new AtomicInteger(0);

	private volatile boolean running = false;
	private Thread workerThread;

	public LogVisitService(Settings settings, StatDBService statDBService) {
		super(settings);
		this.statDBService = statDBService;
	}

	/**
	 * Logs a sign-in (asynchronously).
	 */
	public void logSignin(Long userId, String sessionId, String userAgent) {
		Stat stat = new Stat();
		stat.setAction(Stat.ACTION_SIGNIN);
		stat.setPageId(Stat.ACTION_SIGNIN);
		stat.setSessionId(sessionId);
		stat.setUserAgent(userAgent);
		stat.setTimestamp(OffsetDateTime.now());
		logVisit(stat, userId);
	}

	/**
	 * Logs a document view (asynchronously).
	 */
	public void logDocumentView(Long userId, String sessionId, String userAgent, String documentId) {
		Stat stat = new Stat();
		stat.setAction(Stat.ACTION_VIEW_DOCUMENT);
		stat.setPageId(Stat.DOCUMENT);
		stat.setSessionId(sessionId);
		stat.setUserAgent(userAgent);
		stat.setDocumentId(documentId);
		stat.setTimestamp(OffsetDateTime.now());
		logVisit(stat, userId);
	}

	/**
	 * Logs that the user opened the "Por qué es relevante" panel of a document
	 * (asynchronously). One stat per opening.
	 */
	public void logRelevant(Long userId, String sessionId, String userAgent, String documentId) {
		Stat stat = new Stat();
		stat.setAction(Stat.ACTION_RELEVANT);
		stat.setPageId(Stat.ACTION_RELEVANT);
		stat.setSessionId(sessionId);
		stat.setUserAgent(userAgent);
		stat.setDocumentId(documentId);
		stat.setTimestamp(OffsetDateTime.now());
		logVisit(stat, userId);
	}

	/**
	 * Logs a query executed or opened by the user (asynchronously). One stat per
	 * execution, including a click on a recent query.
	 */
	public void logQuery(Long userId, String sessionId, String userAgent, Long queryId) {
		Stat stat = new Stat();
		stat.setAction(Stat.ACTION_QUERY);
		stat.setPageId(Stat.ACTION_QUERY);
		stat.setSessionId(sessionId);
		stat.setUserAgent(userAgent);
		stat.setQueryId(queryId);
		stat.setTimestamp(OffsetDateTime.now());
		logVisit(stat, userId);
	}

	/**
	 * Enqueues a {@link Stat} for asynchronous persistence. The queue is unbounded
	 * so events are never dropped.
	 *
	 * @param stat   the visit stat to save (must not be {@code null})
	 * @param userId id of the user that performed the action, may be {@code null}
	 */
	public void logVisit(Stat stat, Long userId) {
		if (stat == null)
			return;
		queue.offer(new Entry(stat, userId));
		int currentSize = size.incrementAndGet();
		if (currentSize > 0 && currentSize % WARN_THRESHOLD == 0) {
			logger.warn("LogVisitService queue size -> " + currentSize);
		}
	}

	@PostConstruct
	protected void start() {
		running = true;
		workerThread = new Thread(this::processQueue, "log-visit-worker");
		workerThread.setDaemon(true);
		workerThread.start();
		logger.info("LogVisitService worker thread started");
	}

	@PreDestroy
	protected void stop() {
		running = false;
		if (workerThread != null)
			workerThread.interrupt();
		drainQueue();
		logger.info("LogVisitService worker thread stopped");
	}

	protected StatDBService getStatDBService() {
		return this.statDBService;
	}

	private void processQueue() {
		while (running) {
			try {
				Entry entry = queue.poll();
				if (entry != null) {
					size.decrementAndGet();
					saveStat(entry);
				} else {
					Thread.sleep(POLL_SLEEP_MS);
				}
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				if (!running)
					break;
			} catch (Exception e) {
				logger.error(e, "Error in LogVisitService worker thread");
			}
		}
		drainQueue();
	}

	private void drainQueue() {
		Entry entry;
		while ((entry = queue.poll()) != null) {
			size.decrementAndGet();
			try {
				saveStat(entry);
			} catch (Exception e) {
				logger.error(e, "Error draining LogVisitService queue");
			}
		}
	}

	private void saveStat(Entry entry) {
		try {
			statDBService.saveWithUserId(entry.stat(), entry.userId());
		} catch (Exception e) {
			logger.error(e, "Failed to save stat -> " + entry.stat().toString());
		}
	}

}
