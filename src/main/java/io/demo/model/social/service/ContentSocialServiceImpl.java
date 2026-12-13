package io.demo.model.social.service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.model.social.entity.HighlightKind;
import io.demo.model.social.model.ContentSocialSummary;
import io.demo.model.social.repository.ContentHighlightRepository;
import io.demo.model.social.model.ReactionSummary;
import io.demo.model.social.repository.ContentBookmarkRepository;
import io.demo.model.social.repository.ContentMentionRepository;
import io.demo.model.social.repository.ContentReactionRepository;
import io.demo.model.social.repository.ContentSubscriptionRepository;
import io.demo.model.social.repository.ContentUpvoteRepository;

@Service
public class ContentSocialServiceImpl implements ContentSocialService {

	/** ids per batch; the number of queries depends on the interaction types, not on the ids */
	static final int BATCH_SIZE = 500;

	private final ContentUpvoteRepository upvotes;
	private final ContentReactionRepository reactions;
	private final ContentBookmarkRepository bookmarks;
	private final ContentSubscriptionRepository subscriptions;
	private final ContentMentionRepository mentions;
	private final ContentHighlightRepository highlights;

	public ContentSocialServiceImpl(ContentUpvoteRepository upvotes, ContentReactionRepository reactions, ContentBookmarkRepository bookmarks, ContentSubscriptionRepository subscriptions, ContentMentionRepository mentions,
			ContentHighlightRepository highlights) {
		this.highlights = highlights;
		this.upvotes = upvotes;
		this.reactions = reactions;
		this.bookmarks = bookmarks;
		this.subscriptions = subscriptions;
		this.mentions = mentions;
	}

	@Override
	@Transactional(readOnly = true)
	public ContentSocialSummary getSummary(String contentId, String userId) {
		SocialValidation.id("contentId", contentId);
		return getSummaries(List.of(contentId), userId).get(contentId);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<String, ContentSocialSummary> getSummaries(Collection<String> contentIds, String userId) {

		Set<String> ids = SocialValidation.ids("contentIds", contentIds);
		if (userId != null)
			SocialValidation.id("userId", userId);

		Map<String, ContentSocialSummary> result = new LinkedHashMap<>();
		for (String id : ids) {
			ContentSocialSummary s = new ContentSocialSummary();
			s.setContentId(id);
			result.put(id, s);
		}

		List<String> all = new ArrayList<>(ids);
		for (int from = 0; from < all.size(); from += BATCH_SIZE)
			fill(result, all.subList(from, Math.min(from + BATCH_SIZE, all.size())), userId);

		for (ContentSocialSummary s : result.values())
			s.getReactions().sort(Comparator.comparingLong(ReactionSummary::getCount).reversed().thenComparing(ReactionSummary::getEmoji));

		return result;
	}

	private void fill(Map<String, ContentSocialSummary> result, List<String> batch, String userId) {

		for (Object[] row : upvotes.countByContentIds(batch))
			result.get((String) row[0]).setUpvoteCount(((Number) row[1]).longValue());

		for (Object[] row : reactions.countByContentIds(batch))
			result.get((String) row[0]).getReactions().add(new ReactionSummary((String) row[1], ((Number) row[2]).longValue(), false));

		for (Object[] row : highlights.findByContentIds(batch)) {
			ContentSocialSummary s = result.get((String) row[0]);
			if (HighlightKind.ADMIN.name().equals(row[1]))
				s.setHighlightedByAdmin(true);
			else if (HighlightKind.POST_AUTHOR.name().equals(row[1]))
				s.setHighlightedByAuthor(true);
		}

		if (userId == null)
			return;

		for (String id : upvotes.findContentIdsByUser(userId, batch))
			result.get(id).setUpvotedByCurrentUser(true);

		for (Object[] row : reactions.findByUser(userId, batch))
			for (ReactionSummary r : result.get((String) row[0]).getReactions())
				if (r.getEmoji().equals(row[1]))
					r.setReactedByCurrentUser(true);

		for (String id : new HashSet<>(bookmarks.findContentIdsByUser(userId, batch)))
			result.get(id).setBookmarkedByCurrentUser(true);

		for (String id : new HashSet<>(subscriptions.findContentIdsByUser(userId, batch)))
			result.get(id).setSubscribedByCurrentUser(true);
	}

	@Override
	@Transactional
	public void deleteContentSocialData(String contentId) {
		SocialValidation.id("contentId", contentId);
		upvotes.deleteAllByContent(contentId);
		reactions.deleteAllByContent(contentId);
		bookmarks.deleteAllByContent(contentId);
		subscriptions.deleteAllByContent(contentId);
		mentions.deleteAllByContent(contentId);
		highlights.deleteAllByContent(contentId);
	}
}
