package io.demo.model.social.service;

import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.User;
import io.demo.model.social.repository.ContentMentionRepository;

/**
 * Derived index of mentions. The Markdown in KBEE is the source of truth.
 */
@Service
public class ContentMentionService {

	private final ContentMentionRepository repository;
	private final SocialAuditSupport audit;

	public ContentMentionService(ContentMentionRepository repository, SocialAuditSupport audit) {
		this.repository = repository;
		this.audit = audit;
	}

	@Transactional
	public void replaceMentions(String contentId, Collection<String> mentionedUserIds) {
		replaceMentions(contentId, mentionedUserIds, null);
	}

	/**
	 * Replaces the set of mentions of a content: duplicates are ignored, obsolete
	 * rows are deleted and new ones inserted; unchanged rows (and their dates)
	 * are kept. An empty collection deletes all the mentions.
	 * <p>
	 * Precondition: concurrent updates of the same content must be serialized by
	 * the (future) content write layer.
	 * </p>
	 */
	@Transactional
	public void replaceMentions(String contentId, Collection<String> mentionedUserIds, User auditUser) {
		SocialValidation.id("contentId", contentId);
		Set<String> wanted = SocialValidation.ids("mentionedUserIds", mentionedUserIds);

		Set<String> current = new HashSet<>(repository.findMentionedUserIds(contentId));

		Set<String> obsolete = new HashSet<>(current);
		obsolete.removeAll(wanted);
		if (!obsolete.isEmpty())
			repository.deleteByContentAndUsers(contentId, obsolete);

		long auditUserId = -1;
		for (String id : wanted)
			if (!current.contains(id)) {
				if (auditUserId < 0)
					auditUserId = audit.auditUserId(auditUser);
				repository.insertIfAbsent(contentId, id, auditUserId);
			}
	}

	@Transactional(readOnly = true)
	public List<String> getMentionedUserIds(String contentId) {
		SocialValidation.id("contentId", contentId);
		return repository.findMentionedUserIds(contentId);
	}

	/** most recent first. The caller must filter by current KBEE permissions. */
	@Transactional(readOnly = true)
	public List<String> getMentioningContentIds(String userId) {
		SocialValidation.id("userId", userId);
		return repository.findContentIdsByMentionedUser(userId);
	}
}
