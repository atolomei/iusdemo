package io.demo.model.social.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.User;
import io.demo.model.social.repository.ContentSubscriptionRepository;

/** Subscriptions (interest in following a content). No notifications at this stage. */
@Service
public class ContentSubscriptionService {

	private final ContentSubscriptionRepository repository;
	private final SocialAuditSupport audit;

	public ContentSubscriptionService(ContentSubscriptionRepository repository, SocialAuditSupport audit) {
		this.repository = repository;
		this.audit = audit;
	}

	@Transactional
	public void subscribe(String contentId, String userId) {
		subscribe(contentId, userId, null);
	}

	@Transactional
	public void subscribe(String contentId, String userId, User auditUser) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.insertIfAbsent(contentId, userId, audit.auditUserId(auditUser));
	}

	@Transactional
	public void unsubscribe(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.deleteOne(contentId, userId);
	}

	@Transactional(readOnly = true)
	public boolean isSubscribed(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		return repository.existsByContentIdAndUserId(contentId, userId);
	}

	/** most recent first. The caller must filter by current KBEE permissions. */
	@Transactional(readOnly = true)
	public List<String> getSubscribedContentIds(String userId) {
		SocialValidation.id("userId", userId);
		return repository.findContentIdsByUser(userId);
	}

	@Transactional(readOnly = true)
	public List<String> getSubscriberUserIds(String contentId) {
		SocialValidation.id("contentId", contentId);
		return repository.findUserIdsByContent(contentId);
	}
}
