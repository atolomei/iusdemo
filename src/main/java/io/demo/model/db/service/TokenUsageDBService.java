package io.demo.model.db.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;

import io.demo.model.TokenUsage;
import io.demo.service.Settings;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.transaction.Transactional;

@Service
public class TokenUsageDBService extends BaseDBService<TokenUsage, Long> {

	public TokenUsageDBService(CrudRepository<TokenUsage, Long> repository, Settings settings) {
		super(repository, settings);
	}

	/** latest {@code period_to} stored for the provider (all its keys) */
	@Transactional
	public Optional<OffsetDateTime> getLastCollectedTo(String providerId) {
		CriteriaBuilder cb = getEntityManager().getCriteriaBuilder();
		CriteriaQuery<OffsetDateTime> cq = cb.createQuery(OffsetDateTime.class);
		Root<TokenUsage> root = cq.from(TokenUsage.class);
		cq.select(cb.greatest(root.<OffsetDateTime>get("to"))).where(cb.equal(root.get("providerId"), providerId));
		return Optional.ofNullable(getEntityManager().createQuery(cq).getSingleResult());
	}

	/**
	 * Inserts the row, or updates the existing one with the same provider, key and
	 * period (so re-collecting a period is idempotent).
	 */
	@Transactional
	public TokenUsage upsert(TokenUsage u) {
		CriteriaBuilder cb = getEntityManager().getCriteriaBuilder();
		CriteriaQuery<TokenUsage> cq = cb.createQuery(TokenUsage.class);
		Root<TokenUsage> root = cq.from(TokenUsage.class);
		cq.select(root).where(cb.equal(root.get("providerId"), u.getProviderId()), cb.equal(root.get("providerKeyName"), u.getProviderKeyName()), cb.equal(root.get("from"), u.getFrom()),
				cb.equal(root.get("to"), u.getTo()));

		List<TokenUsage> existing = getEntityManager().createQuery(cq).setMaxResults(1).getResultList();
		if (existing.isEmpty())
			return save(u);

		TokenUsage e = existing.get(0);
		e.setTotalTokens(u.getTotalTokens());
		e.setTotalSpent(u.getTotalSpent());
		return save(e);
	}

	/**
	 * Rows whose period starts in [from, to).
	 * 
	 * @param from inclusive, {@code null} for no lower bound
	 * @param to   exclusive, {@code null} for no upper bound
	 */
	@Transactional
	public List<TokenUsage> findBetween(OffsetDateTime from, OffsetDateTime to) {
		CriteriaBuilder cb = getEntityManager().getCriteriaBuilder();
		CriteriaQuery<TokenUsage> cq = cb.createQuery(TokenUsage.class);
		Root<TokenUsage> root = cq.from(TokenUsage.class);

		Predicate p = cb.conjunction();
		if (from != null)
			p = cb.and(p, cb.greaterThanOrEqualTo(root.<OffsetDateTime>get("from"), from));
		if (to != null)
			p = cb.and(p, cb.lessThan(root.<OffsetDateTime>get("from"), to));

		cq.select(root).where(p).orderBy(cb.asc(root.get("from")));
		return getEntityManager().createQuery(cq).getResultList();
	}

	@Override
	public String toJSON() {
		return null;
	}

	@Override
	protected Class<TokenUsage> getEntityClass() {
		return TokenUsage.class;
	}
}
