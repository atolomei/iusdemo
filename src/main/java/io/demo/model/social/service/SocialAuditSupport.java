package io.demo.model.social.service;

import java.util.List;

import org.springframework.stereotype.Component;

import io.demo.model.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;

/**
 * Resolves the local {@link User} used as {@code lastModifiedUser} (audit) of
 * the social rows. The social ids (userId) are external KBEE ids and are never
 * used as local FK.
 */
@Component
public class SocialAuditSupport {

	@PersistenceContext
	private EntityManager entityManager;

	/**
	 * @param auditUser optional; if null (or without id) the local "root" user is
	 *                  used as system user
	 * @return id of the local user
	 */
	public long auditUserId(User auditUser) {
		if (auditUser != null && auditUser.getId() != null)
			return auditUser.getId();

		CriteriaBuilder cb = entityManager.getCriteriaBuilder();
		CriteriaQuery<Long> cq = cb.createQuery(Long.class);
		Root<User> root = cq.from(User.class);
		cq.select(root.get("id")).where(cb.equal(root.get("name"), "root"));
		List<Long> ids = entityManager.createQuery(cq).setMaxResults(1).getResultList();
		if (ids.isEmpty())
			throw new IllegalStateException("Database does not have user with name=='root'");
		return ids.get(0);
	}
}
