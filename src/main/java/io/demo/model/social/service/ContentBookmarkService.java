package io.demo.model.social.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.User;
import io.demo.model.social.repository.ContentBookmarkRepository;

/** Private bookmarks (favorites). Personal data: must not be exposed to other users. */
@Service
public class ContentBookmarkService {

	private final ContentBookmarkRepository repository;
	private final SocialAuditSupport audit;

	public ContentBookmarkService(ContentBookmarkRepository repository, SocialAuditSupport audit) {
		this.repository = repository;
		this.audit = audit;
	}

	@Transactional
	public void addBookmark(String contentId, String userId) {
		addBookmark(contentId, userId, null);
	}

	@Transactional
	public void addBookmark(String contentId, String userId, User auditUser) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.insertIfAbsent(contentId, userId, audit.auditUserId(auditUser));
	}

	@Transactional
	public void removeBookmark(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		repository.deleteOne(contentId, userId);
	}

	@Transactional(readOnly = true)
	public boolean hasBookmark(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		SocialValidation.id("userId", userId);
		return repository.existsByContentIdAndUserId(contentId, userId);
	}

	/** most recent first. The caller must filter by current KBEE permissions. */
	@Transactional(readOnly = true)
	public List<String> getBookmarkedContentIds(String userId) {
		SocialValidation.id("userId", userId);
		return repository.findContentIdsByUser(userId);
	}
}
