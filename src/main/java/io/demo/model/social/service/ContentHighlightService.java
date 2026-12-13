package io.demo.model.social.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.User;
import io.demo.model.social.entity.HighlightKind;
import io.demo.model.social.repository.ContentHighlightRepository;

/**
 * Highlights of posts and responses. Highlight/remove are idempotent. Who may
 * highlight (admins; post author for responses) must be enforced by the
 * caller.
 */
@Service
public class ContentHighlightService {

	private final ContentHighlightRepository repository;
	private final SocialAuditSupport audit;

	public ContentHighlightService(ContentHighlightRepository repository, SocialAuditSupport audit) {
		this.repository = repository;
		this.audit = audit;
	}

	@Transactional
	public void highlight(String contentId, HighlightKind kind, String userId) {
		highlight(contentId, kind, userId, null);
	}

	@Transactional
	public void highlight(String contentId, HighlightKind kind, String userId, User auditUser) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		if (kind == null)
			throw new IllegalArgumentException("kind is required");
		repository.insertIfAbsent(contentId, kind.name(), userId, audit.auditUserId(auditUser));
	}

	@Transactional
	public void removeHighlight(String contentId, HighlightKind kind) {
		SocialValidation.id("contentId", contentId);
		if (kind == null)
			throw new IllegalArgumentException("kind is required");
		repository.deleteOne(contentId, kind.name());
	}

	@Transactional(readOnly = true)
	public boolean isHighlighted(String contentId, HighlightKind kind) {
		SocialValidation.id("contentId", contentId);
		if (kind == null)
			throw new IllegalArgumentException("kind is required");
		return repository.existsByContentIdAndKind(contentId, kind.name());
	}

	/** ids of the contents (posts or responses) highlighted by the user. The caller must filter by permissions. */
	@Transactional(readOnly = true)
	public java.util.List<String> getHighlightedContentIds(String userId) {
		SocialValidation.id("userId", userId);
		return repository.findContentIdsByUser(userId);
	}
}
