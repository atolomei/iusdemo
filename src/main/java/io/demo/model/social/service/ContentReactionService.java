package io.demo.model.social.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.User;
import io.demo.model.social.repository.ContentReactionRepository;

/** Emoji reactions. Add/remove are idempotent; emojis are validated against the {@link EmojiCatalog}. */
@Service
public class ContentReactionService {

	private final ContentReactionRepository repository;
	private final SocialAuditSupport audit;
	private final EmojiCatalog emojis;

	public ContentReactionService(ContentReactionRepository repository, SocialAuditSupport audit, EmojiCatalog emojis) {
		this.repository = repository;
		this.audit = audit;
		this.emojis = emojis;
	}

	@Transactional
	public void addReaction(String contentId, String userId, String emoji) {
		addReaction(contentId, userId, emoji, null);
	}

	@Transactional
	public void addReaction(String contentId, String userId, String emoji, User auditUser) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		String e = emojis.canonicalize(emoji);
		repository.insertIfAbsent(contentId, userId, e, audit.auditUserId(auditUser));
	}

	@Transactional
	public void removeReaction(String contentId, String userId, String emoji) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.deleteOne(contentId, userId, emojis.canonicalize(emoji));
	}

	@Transactional(readOnly = true)
	public boolean hasReaction(String contentId, String userId, String emoji) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		return repository.existsByContentIdAndUserIdAndEmoji(contentId, userId, emojis.canonicalize(emoji));
	}
}
