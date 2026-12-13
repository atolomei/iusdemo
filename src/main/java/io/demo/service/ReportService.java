package io.demo.service;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import org.springframework.stereotype.Service;

import io.demo.model.Query;
import io.demo.model.Stat;
import io.demo.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.Tuple;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.transaction.Transactional;

/**
 * Generates the data of the system usage reports (sessions, queries and
 * documents opened), aggregated by day or by user.
 * <ul>
 * <li>sessions: {@link Stat} with action {@link Stat#ACTION_SIGNIN}</li>
 * <li>contents: {@link Stat} with action {@link Stat#ACTION_VIEW_DOCUMENT}</li>
 * <li>queries: {@link Stat} with action {@link Stat#ACTION_QUERY} (one per
 * query executed or opened by the user)</li>
 * </ul>
 */
@Service
public class ReportService extends BaseService {

	public static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd-MM-yyyy - EEE");

	private static final int SESSION = 0;
	private static final int QUERY = 1;
	private static final int CONTENT = 2;
	private static final int RELEVANT = 3;
	private static final int TYPES = 4;

	@PersistenceContext
	private EntityManager entityManager;

	public ReportService(Settings settings) {
		super(settings);
	}

	/** One row of a usage report. */
	public static class UsageRow implements Serializable {

		private static final long serialVersionUID = 1L;

		private final String label;
		private final long sessions;
		private final long queries;
		private final long contents;
		private final long relevant;

		public UsageRow(String label, long sessions, long queries, long contents, long relevant) {
			this.label = label;
			this.sessions = sessions;
			this.queries = queries;
			this.contents = contents;
			this.relevant = relevant;
		}

		public long getRelevant() {
			return relevant;
		}

		public String getLabel() {
			return label;
		}

		public long getSessions() {
			return sessions;
		}

		public long getQueries() {
			return queries;
		}

		public long getContents() {
			return contents;
		}
	}

	private record Event(OffsetDateTime ts, Long userId, int type) {
	}

	/**
	 * Global usage by day, ordered by date asc (all days in the range are
	 * returned, including the ones without activity).
	 * 
	 * @param excludeInternal if true, activity of users flagged as internal is
	 *                        not counted
	 */
	@Transactional
	public List<UsageRow> usageByDay(LocalDate from, LocalDate to, boolean excludeInternal, ZoneId zone) {
		List<Event> events = load(from, to, zone, null, excludeInternal, false);
		return groupByDay(events, from, to, zone);
	}

	/**
	 * Usage by user, ordered by last name, first name. Only users with activity
	 * in the range are returned.
	 */
	@Transactional
	public List<UsageRow> usageByUser(LocalDate from, LocalDate to, ZoneId zone) {

		List<Event> events = load(from, to, zone, null, false, true);

		Map<Long, long[]> map = new HashMap<>();
		for (Event e : events)
			map.computeIfAbsent(e.userId(), k -> new long[TYPES])[e.type()]++;

		record Named(String sortKey, UsageRow row) {
		}

		List<Named> named = new ArrayList<>();
		for (Map.Entry<Long, long[]> en : map.entrySet()) {
			User u = entityManager.find(User.class, en.getKey());
			String label = u != null ? lastFirstName(u) : ("#" + en.getKey());
			long[] c = en.getValue();
			named.add(new Named(label.toLowerCase(), new UsageRow(label, c[SESSION], c[QUERY], c[CONTENT], c[RELEVANT])));
		}
		named.sort((a, b) -> a.sortKey().compareTo(b.sortKey()));

		List<UsageRow> rows = new ArrayList<>();
		for (Named n : named)
			rows.add(n.row());
		return rows;
	}

	/** Activity of one user by day, ordered by date asc. */
	@Transactional
	public List<UsageRow> activityByUser(Long userId, LocalDate from, LocalDate to, ZoneId zone) {
		List<Event> events = load(from, to, zone, userId, false, false);
		return groupByDay(events, from, to, zone);
	}

	/** "Last, First" (falls back to the username) */
	public static String lastFirstName(User u) {
		String last = u.getLastName() != null ? u.getLastName().trim() : "";
		String first = u.getFirstName() != null ? u.getFirstName().trim() : "";
		if (last.isEmpty() && first.isEmpty())
			return u.getName() != null ? u.getName() : "";
		if (last.isEmpty())
			return first;
		if (first.isEmpty())
			return last;
		return last + ", " + first;
	}

	private List<UsageRow> groupByDay(List<Event> events, LocalDate from, LocalDate to, ZoneId zone) {

		Map<LocalDate, long[]> map = new TreeMap<>();
		for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1))
			map.put(d, new long[TYPES]);

		for (Event e : events) {
			LocalDate d = e.ts().atZoneSameInstant(zone).toLocalDate();
			long[] c = map.get(d);
			if (c != null)
				c[e.type()]++;
		}

		List<UsageRow> rows = new ArrayList<>();
		for (Map.Entry<LocalDate, long[]> en : map.entrySet()) {
			long[] c = en.getValue();
			rows.add(new UsageRow(DAY_FORMAT.format(en.getKey()), c[SESSION], c[QUERY], c[CONTENT], c[RELEVANT]));
		}
		return rows;
	}

	private List<Event> load(LocalDate from, LocalDate to, ZoneId zone, Long userId, boolean excludeInternal, boolean onlyWithUser) {

		OffsetDateTime f = from.atStartOfDay(zone).toOffsetDateTime();
		OffsetDateTime t = to.plusDays(1).atStartOfDay(zone).toOffsetDateTime();

		List<Event> events = new ArrayList<>();
		CriteriaBuilder cb = entityManager.getCriteriaBuilder();

		// sessions, queries and contents (all from the stat table)
		{
			CriteriaQuery<Tuple> cq = cb.createTupleQuery();
			Root<Stat> r = cq.from(Stat.class);
			Join<Stat, User> u = r.join("user", JoinType.LEFT);
			cq.multiselect(r.get("timestamp"), u.get("id"), r.get("action"));

			List<Predicate> ps = new ArrayList<>();
			ps.add(r.get("action").in(Stat.ACTION_SIGNIN, Stat.ACTION_VIEW_DOCUMENT, Stat.ACTION_QUERY, Stat.ACTION_RELEVANT));
			ps.add(cb.greaterThanOrEqualTo(r.<OffsetDateTime>get("timestamp"), f));
			ps.add(cb.lessThan(r.<OffsetDateTime>get("timestamp"), t));
			addUserPredicates(cb, ps, u, userId, excludeInternal, onlyWithUser);
			cq.where(ps.toArray(new Predicate[0]));

			for (Tuple tp : entityManager.createQuery(cq).getResultList()) {
				String action = tp.get(2, String.class);
				int type = Stat.ACTION_SIGNIN.equals(action) ? SESSION
						: Stat.ACTION_QUERY.equals(action) ? QUERY
						: Stat.ACTION_RELEVANT.equals(action) ? RELEVANT
						: CONTENT;
				events.add(new Event(tp.get(0, OffsetDateTime.class), tp.get(1, Long.class), type));
			}
		}

		events.removeIf(e -> e.ts() == null);
		return events;
	}

	private void addUserPredicates(CriteriaBuilder cb, List<Predicate> ps, Join<?, User> u, Long userId, boolean excludeInternal, boolean onlyWithUser) {

		if (userId != null)
			ps.add(cb.equal(u.get("id"), userId));

		if (onlyWithUser)
			ps.add(cb.isNotNull(u.get("id")));

		if (excludeInternal)
			ps.add(cb.or(cb.isNull(u.get("id")), cb.isNull(u.get("internal")), cb.isFalse(u.<Boolean>get("internal"))));
	}
}
