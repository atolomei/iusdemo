package io.demo.model.db.service;

import java.time.OffsetDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.model.ObjectState;
import io.demo.model.User;
import io.demo.model.UserSelections;
import io.demo.service.Settings;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.transaction.Transactional;

/**
 * CRUD of {@link UserSelections}, with an asynchronous key / value access.
 * <p>
 * {@link #set} updates a RAM cache and returns, a background worker thread
 * saves the changed users to the database. Changes not yet saved are lost if
 * the server crashes, which is acceptable for this data.
 * </p>
 */
@Service
public class UserSelectionsDBService extends DBService<UserSelections, Long> {

	static private Logger logger = Logger.getLogger(UserSelectionsDBService.class.getName());

	private static final long POLL_SLEEP_MS = 1000;
	private static final long STOP_TIMEOUT_MS = 5000;

	/** user id -> immutable map of selections */
	private final Map<Long, Map<String, String>> cache = new ConcurrentHashMap<>();

	/** ids of the users pending to be saved, each one is queued only once */
	private final Set<Long> pending = ConcurrentHashMap.newKeySet();
	private final ConcurrentLinkedQueue<Long> queue = new ConcurrentLinkedQueue<>();

	private volatile boolean running = false;
	private Thread workerThread;

	public UserSelectionsDBService(CrudRepository<UserSelections, Long> repository, Settings settings) {
		super(repository, settings);
	}

	/**
	 * Updates a value of the user (saved asynchronously). A {@code null} value
	 * removes the key.
	 */
	public void set(User user, String key, String value) {
		if (user == null || user.getId() == null || key == null)
			return;

		Long userId = user.getId();

		// without the stored values the row would be overwritten with a partial map
		if (load(userId) == null)
			return;

		boolean[] changed = { false };

		cache.computeIfPresent(userId, (id, current) -> {
			if (Objects.equals(current.get(key), value))
				return current;
			Map<String, String> map = new HashMap<>(current);
			if (value == null)
				map.remove(key);
			else
				map.put(key, value);
			changed[0] = true;
			return Map.copyOf(map);
		});

		if (changed[0] && pending.add(userId))
			queue.offer(userId);
	}

	/** @return the value, or {@code null} if there is none */
	public String get(User user, String key) {
		return get(user, key, null);
	}

	public String get(User user, String key, String defaultValue) {
		if (user == null || user.getId() == null || key == null)
			return defaultValue;
		Map<String, String> map = load(user.getId());
		if (map == null)
			return defaultValue;
		return map.getOrDefault(key, defaultValue);
	}

	@Transactional
	public Optional<UserSelections> getByUser(User user) {
		return findByUserId(user.getId());
	}

	/** deletes the selections of the user (cache and database) */
	public synchronized void delete(User user) {
		cache.remove(user.getId());
		pending.remove(user.getId());
		queue.remove(user.getId());
		findByUserId(user.getId()).ifPresent(s -> getRepository().delete(s));
	}

	@Override
	public String toJSON() {
		return null;
	}

	@Override
	protected Class<UserSelections> getEntityClass() {
		return UserSelections.class;
	}

	@PostConstruct
	protected void onInitialize() {
		super.register(getEntityClass(), this);
		running = true;
		workerThread = new Thread(this::processQueue, "user-selections-worker");
		workerThread.setDaemon(true);
		workerThread.start();
		logger.info("UserSelectionsDBService worker thread started");
	}

	@PreDestroy
	protected void stop() {
		running = false;
		if (workerThread != null) {
			try {
				workerThread.join(STOP_TIMEOUT_MS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
		drainQueue();
		logger.info("UserSelectionsDBService worker thread stopped");
	}

	/** cached values of the user, or {@code null} if they can not be read */
	private Map<String, String> load(Long userId) {
		Map<String, String> map = cache.get(userId);
		if (map != null)
			return map;
		try {
			Map<String, String> stored = new HashMap<>(findByUserId(userId).map(UserSelections::getSelections).orElseGet(HashMap::new));
			stored.values().removeIf(Objects::isNull);
			cache.putIfAbsent(userId, Map.copyOf(stored));
			return cache.get(userId);
		} catch (Exception e) {
			logger.error(e, "could not read the selections of user -> " + userId);
			return null;
		}
	}

	private Optional<UserSelections> findByUserId(Long userId) {
		CriteriaBuilder cb = getEntityManager().getCriteriaBuilder();
		CriteriaQuery<UserSelections> cq = cb.createQuery(UserSelections.class);
		Root<UserSelections> root = cq.from(UserSelections.class);
		cq.select(root).where(cb.equal(root.get("luser").get("id"), userId));
		List<UserSelections> list = getEntityManager().createQuery(cq).getResultList();
		return list.isEmpty() ? Optional.empty() : Optional.of(list.get(0));
	}

	private void processQueue() {
		while (running) {
			try {
				if (!saveNext())
					Thread.sleep(POLL_SLEEP_MS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
				break;
			} catch (Exception e) {
				logger.error(e, "Error in UserSelectionsDBService worker thread");
			}
		}
	}

	private void drainQueue() {
		while (saveNext()) {
			// until the queue is empty
		}
	}

	/** @return false if there was nothing to save */
	private boolean saveNext() {
		Long userId = queue.poll();
		if (userId == null)
			return false;
		// removed before reading the cache, so later changes are queued again
		pending.remove(userId);
		try {
			persist(userId);
		} catch (Exception e) {
			logger.error(e, "Failed to save the selections of user -> " + userId);
		}
		return true;
	}

	/** the repository provides the transaction */
	private synchronized void persist(Long userId) {
		Map<String, String> values = cache.get(userId);
		if (values == null)
			return;

		UserSelections selections = findByUserId(userId).orElseGet(() -> {
			User user = getEntityManager().getReference(User.class, userId);
			UserSelections s = new UserSelections();
			s.setLuser(user);
			s.setLastModifiedUser(user);
			s.setName("userselections-" + userId);
			s.setState(ObjectState.EDITION);
			return s;
		});

		selections.setSelections(new HashMap<>(values));
		selections.setLastModified(OffsetDateTime.now());
		getRepository().save(selections);
	}
}
