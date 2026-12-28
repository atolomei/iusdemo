package io.demo.service;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.service.rag.KbeeRAGClient;
import io.demo.service.rag.SearchAuditRequest;
import io.demo.service.rag.SearchAuditResponse;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * <p>
 * Local cache of the recent queries saved on the RAG server.
 * </p>
 * <p>
 * The server returns every recent query together with its full response, which
 * is slow. This service polls the server asynchronously every
 * {@link Settings#getRecentQueriesPollMinutes()} minutes and keeps only a light
 * view of each query ({@link RecentQuery}) in memory, so callers (e.g. the
 * search form) never wait for the server.
 * </p>
 * <p>
 * One snapshot is kept for the "all users" list and one per user requested via
 * {@link #getMyRecentServerQueries(String, int)}. Snapshots of users not
 * requested within {@link Settings#getRecentQueriesUserTtlMinutes()} minutes
 * are evicted.
 * </p>
 */
@Service
public class RecentQueriesService extends BaseService {

	static private Logger logger = Logger.getLogger(RecentQueriesService.class.getName());

	/** server limit of {@code /api/audit/searches} */
	private static final int SERVER_MAX_LIMIT = 200;

	/** key of the "all users" snapshot (cannot clash with a user name) */
	private static final String ALL_KEY = "\u0000all";

	/**
	 * wait before refreshing after a search, so the server can persist the audit
	 */
	private static final long AFTER_SEARCH_DELAY_SECONDS = 3;

	/** Light, serializable view of a recent query. */
	public record RecentQuery(String id, String question, String userId, OffsetDateTime startedAt, String result, Integer requestedTopK, Map<String, String> parameters) implements Serializable {

		public RecentQuery(String id, String question, String userId, OffsetDateTime startedAt, String result) {
			this(id, question, userId, startedAt, result, null, Map.of());
		}
	}

	/** Finds a cached recent query by audit id (no call to the server). */
	public RecentQuery findRecent(String id) {
		if (id == null)
			return null;
		for (Entry e : entries.values())
			for (RecentQuery q : e.items)
				if (id.equals(q.id()))
					return q;
		return null;
	}

	/** max number of server responses kept in memory (LRU) */
	private static final int MAX_STORED_RESPONSES = 600;

	/** responses already downloaded from the server, by audit id */
	private final Map<String, io.demo.service.rag.RagResponse> responses = java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<String, io.demo.service.rag.RagResponse>(64, 0.75f, true) {
		private static final long serialVersionUID = 1L;

		@Override
		protected boolean removeEldestEntry(Map.Entry<String, io.demo.service.rag.RagResponse> eldest) {
			return size() > MAX_STORED_RESPONSES;
		}
	});

	private static class Entry {
		/** userId filter sent to the server, null -> all users */
		final String serverUser;
		volatile List<RecentQuery> items = List.of();
		volatile long lastAccess = System.currentTimeMillis();
		volatile long lastRefresh = 0;
		final AtomicBoolean refreshing = new AtomicBoolean(false);

		Entry(String serverUser) {
			this.serverUser = serverUser;
		}
	}

	private final Map<String, Entry> entries = new ConcurrentHashMap<>();

	@Autowired
	private KbeeRAGClient kbeeRAGClient;

	private ScheduledExecutorService executor;

	public RecentQueriesService(Settings settings, KbeeRAGClient kbeeRAGClient) {
		super(settings);
		this.kbeeRAGClient = kbeeRAGClient;
	}

	/**
	 * Response already downloaded from the server for the given recent query id, or
	 * null if it is not (or no longer) available. Never calls the server.
	 */
	public io.demo.service.rag.RagResponse getStoredResponse(String id) {
		return id == null ? null : responses.get(id);
	}

	@PostConstruct
	public void init() {

		if (!getSettings().isRecentQueriesEnabled()) {
			logger.debug("recent queries cache disabled");
			return;
		}

		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "recent-queries-poll");
			t.setDaemon(true);
			return t;
		});

		long minutes = Math.max(1, getSettings().getRecentQueriesPollMinutes());

		// first load starts right away in the background, then every n minutes
		executor.scheduleWithFixedDelay(this::refreshAll, 0, minutes, TimeUnit.MINUTES);
	}

	@PreDestroy
	public void stop() {
		if (executor != null)
			executor.shutdownNow();
	}

	/**
	 * Most recent queries of all users, from the local cache. Never calls the
	 * server on the caller's thread; returns an empty list until the first load
	 * completes.
	 */
	public List<RecentQuery> getRecentServerQueries(int limit) {
		return get(ALL_KEY, null, limit);
	}

	/**
	 * Most recent queries of the given user, from the local cache.
	 *
	 * @param username the (session) user name. If the server does not support the
	 *                 userId parameter ({@link Settings#isRagUserIdEnabled()} is
	 *                 false) the shared server user is used instead.
	 */
	public List<RecentQuery> getMyRecentServerQueries(String username, int limit) {
		String serverUser = toServerUser(username);
		return get(serverUser, serverUser, limit);
	}

	/**
	 * To be called after a search was executed: refreshes, in the background and
	 * after a short delay, the cached snapshots that are already in use (the user's
	 * and the "all users" one).
	 */
	public void onSearchExecuted(String username) {
		if (executor == null)
			return;
		refreshLater(ALL_KEY);
		refreshLater(toServerUser(username));
	}

	/** User filter sent to the server for the given session user name. */
	private String toServerUser(String username) {
		if (getSettings().isRagUserIdEnabled() && username != null && !username.isBlank())
			return username;
		return getSettings().getRagUser();
	}

	private List<RecentQuery> get(String key, String serverUser, int limit) {

		Entry entry = entries.get(key);

		if (entry == null) {
			evictIfNeeded();
			entry = entries.computeIfAbsent(key, k -> new Entry(serverUser));
		}

		entry.lastAccess = System.currentTimeMillis();

		// never loaded -> load in the background; the caller gets what is cached
		if (entry.lastRefresh == 0)
			refreshAsync(key);

		List<RecentQuery> items = entry.items;
		return (limit > 0 && items.size() > limit) ? items.subList(0, limit) : items;
	}

	private void refreshLater(String key) {
		if (entries.containsKey(key)) {
			try {
				executor.schedule(() -> refresh(key), AFTER_SEARCH_DELAY_SECONDS, TimeUnit.SECONDS);
			} catch (Exception e) {
				logger.debug("could not schedule recent queries refresh -> " + e.getMessage());
			}
		}
	}

	private void refreshAsync(String key) {
		if (executor == null)
			return;
		try {
			executor.execute(() -> refresh(key));
		} catch (Exception e) {
			logger.debug("could not schedule recent queries refresh -> " + e.getMessage());
		}
	}

	/** Periodic task: refreshes every active snapshot and evicts the idle ones. */
	private void refreshAll() {
		try {
			long ttl = TimeUnit.MINUTES.toMillis(getSettings().getRecentQueriesUserTtlMinutes());
			long now = System.currentTimeMillis();

			entries.entrySet().removeIf(e -> !ALL_KEY.equals(e.getKey()) && now - e.getValue().lastAccess > ttl);

			// the "all users" snapshot is always kept warm
			entries.computeIfAbsent(ALL_KEY, k -> new Entry(null));

			for (String key : new ArrayList<>(entries.keySet()))
				refresh(key);

		} catch (Throwable e) {
			// never let the exception cancel the periodic task
			logger.error(e, "recent queries refresh failed");
		}
	}

	private void refresh(String key) {

		Entry entry = entries.get(key);

		if (entry == null || !entry.refreshing.compareAndSet(false, true))
			return;

		try {
			long start = System.currentTimeMillis();

			int size = Math.min(SERVER_MAX_LIMIT, Math.max(1, getSettings().getRecentQueriesFetchSize()));

			List<SearchAuditResponse> list = kbeeRAGClient.getAuditSearches(new SearchAuditRequest(entry.serverUser, null, null, size, 0));

			List<RecentQuery> items = new ArrayList<>(list.size());
			for (SearchAuditResponse r : list) {
				if (r.question() == null || r.question().isBlank())
					continue;
				String id = r.id() != null ? r.id().toString() : null;
				if (id != null && r.response() != null)
					responses.put(id, r.response());
				java.util.Map<String, String> params = new java.util.HashMap<>();
				if (r.parameters() != null)
					r.parameters().forEach((k, v) -> {
						if (k != null && v != null) {
							// array parameters (subjects, judges) are flattened to "a, b"
							if (v instanceof java.util.Collection<?> c)
								params.put(k, c.stream().map(String::valueOf).collect(java.util.stream.Collectors.joining("; ")));
							else
								params.put(k, String.valueOf(v));
						}
					});
				items.add(new RecentQuery(id, r.question(), r.userId(), r.startedAt(), r.result() != null ? r.result().name() : null, r.requestedTopK(), java.util.Map.copyOf(params)));
			}

			entry.items = List.copyOf(items);
			entry.lastRefresh = System.currentTimeMillis();

			logger.debug("recent queries refreshed (" + (entry.serverUser != null ? entry.serverUser : "all") + ") -> " + items.size() + " in " + (System.currentTimeMillis() - start) + " ms");

		} catch (Throwable e) {
			// keep the previous snapshot
			logger.error(e, "could not refresh recent queries from the RAG server");
			if (entry.lastRefresh == 0)
				entry.lastRefresh = System.currentTimeMillis(); // do not retry on every request, wait for the next poll
		} finally {
			entry.refreshing.set(false);
		}
	}

	
	public void forceEvictAll() {

	 
	
	
	}
	
	/**
	 * Removes the least recently used user snapshots when the maximum is reached.
	 */
	private void evictIfNeeded() {
		int max = Math.max(1, getSettings().getRecentQueriesMaxUsers());
		while (entries.size() >= max) {
			String oldest = null;
			long oldestAccess = Long.MAX_VALUE;
			for (Map.Entry<String, Entry> e : entries.entrySet()) {
				if (ALL_KEY.equals(e.getKey()))
					continue;
				if (e.getValue().lastAccess < oldestAccess) {
					oldestAccess = e.getValue().lastAccess;
					oldest = e.getKey();
				}
			}
			if (oldest == null)
				return;
			entries.remove(oldest);
		}
	}
}
