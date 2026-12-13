package io.demo.model.social.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.User;
import io.demo.model.social.repository.ContentUpvoteRepository;

/**
 * Upvotes. Add/remove are idempotent. The optional {@code auditUser} is the
 * local user stored as lastModifiedUser (default: root).
 */
@Service
public class ContentUpvoteService {

	private final ContentUpvoteRepository repository;
	private final SocialAuditSupport audit;

	public ContentUpvoteService(ContentUpvoteRepository repository, SocialAuditSupport audit) {
		this.repository = repository;
		this.audit = audit;
	}

	@Transactional
	public void addUpvote(String contentId, String userId) {
		addUpvote(contentId, userId, null);
	}

	@Transactional
	public void addUpvote(String contentId, String userId, User auditUser) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.insertIfAbsent(contentId, userId, audit.auditUserId(auditUser));
	}

	@Transactional
	public void removeUpvote(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.deleteOne(contentId, userId);
	}

	@Transactional(readOnly = true)
	public boolean hasUpvote(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		return repository.existsByContentIdAndUserId(contentId, userId);
	}

	@Transactional(readOnly = true)
	public long countUpvotes(String contentId) {
		SocialValidation.id("contentId", contentId);
		return repository.countByContentId(contentId);
	}
	
	/** ids of the contents (posts or responses) starred by the user. The caller must filter by permissions. */
	@Transactional(readOnly = true)
	public java.util.List<String> findContentIdsByUser(String userId) {
		SocialValidation.id("userId", userId);
		return repository.findContentIdsByUser(userId);
	}

	/** ids of the users that starred the content (oldest first), at most {@code max} */
	@Transactional(readOnly = true)
	public java.util.List<String> findUserIdsByContent(String contentId, int max) {
		SocialValidation.id("contentId", contentId);
		return repository.findUserIdsByContent(contentId, org.springframework.data.domain.PageRequest.of(0, Math.max(1, max)));
	}

}
