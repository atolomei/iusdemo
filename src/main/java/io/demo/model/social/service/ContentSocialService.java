package io.demo.model.social.service;

import java.util.Collection;
import java.util.Map;

import io.demo.model.social.model.ContentSocialSummary;

/** Aggregated social information. Internal service: no authorization. */
public interface ContentSocialService {

	/** @param userId current user (external KBEE id); null -> personal flags are false */
	ContentSocialSummary getSummary(String contentId, String userId);

	/**
	 * One entry per distinct requested id (first-occurrence order), even without
	 * interactions. Empty map for an empty collection.
	 */
	Map<String, ContentSocialSummary> getSummaries(Collection<String> contentIds, String userId);

	/** Deletes every social row of the content (5 tables) in one local transaction. Idempotent. */
	void deleteContentSocialData(String contentId);
}
