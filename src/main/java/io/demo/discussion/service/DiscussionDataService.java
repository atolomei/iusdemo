package io.demo.discussion.service;

import java.util.List;
import java.util.Optional;

import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionResponse;
import io.demo.discussion.model.DiscussionUser;

/**
 * Read contract of the Ateneo data. PROVISIONAL: it does not implement
 * authorization. Before connecting real data, the authenticated identity and
 * the KBEE permissions must be enforced in every operation (including
 * resources and references).
 */
public interface DiscussionDataService {

	/** all groups; empty list if none */
	List<DiscussionGroup> getDiscussionGroups();

	Optional<DiscussionGroup> getDiscussionGroup(String groupId);

	/**
	 * Discussions of the group, metadata only (no markdown, no responses), ordered
	 * by lastActivityAt descending (ties by id). Empty if the group does not exist.
	 */
	List<Discussion> getDiscussions(String groupId);

	/** full detail: markdown and complete responses */
	Optional<Discussion> getDiscussion(String discussionId);

	/**
	 * Responses of the discussion in chronological order (ties by id). Empty if the
	 * discussion does not exist.
	 */
	List<DiscussionResponse> getResponses(String discussionId);

	Optional<DiscussionResponse> getResponse(String responseId);

	/**
	 * Markdown body of a discussion or response.
	 *
	 * @throws java.util.NoSuchElementException if the content does not exist
	 */
	String getMarkdown(String contentId);

	/* ------------------------------------------------------------------ */
	/* Groups administration                                               */
	/* ------------------------------------------------------------------ */

	/** creates a new (active) group with the given name */
	DiscussionGroup createDiscussionGroup(String name);

	/**
	 * saves name, description and active status of the group. Members and
	 * administrators are not modified.
	 *
	 * @throws java.util.NoSuchElementException if the group does not exist
	 */
	DiscussionGroup saveDiscussionGroup(DiscussionGroup group);

	/** users that can be added as members of a group */
	List<DiscussionUser> getUsers();

	/** @throws java.util.NoSuchElementException if group or user do not exist */
	DiscussionGroup addMember(String groupId, String userId);

	/** @throws java.util.NoSuchElementException if the group does not exist */
	DiscussionGroup removeMember(String groupId, String userId);

	/** @throws java.util.NoSuchElementException if group or user do not exist */
	DiscussionGroup addAdministrator(String groupId, String userId);

	/**
	 * @throws java.util.NoSuchElementException if the group does not exist
	 * @throws IllegalStateException            if the user is the last administrator
	 */
	DiscussionGroup removeAdministrator(String groupId, String userId);

	/* ------------------------------------------------------------------ */
	/* Messages (discussions) of a user                                    */
	/* ------------------------------------------------------------------ */

	/**
	 * Maps an application user to a {@link DiscussionUser} (never null: if there
	 * is no match a new representation is returned).
	 */
	DiscussionUser resolveUser(String username, String displayName);

	/** active groups the user belongs to */
	List<DiscussionGroup> getUserGroups(String username);

	/** discussions (metadata only) of all the given groups, latest activity first */
	List<Discussion> getDiscussions(List<String> groupIds);

	/**
	 * One page of discussions (metadata only) matching the criteria, filtered and
	 * sorted by the data source. Upvote counts are included.
	 *
	 * @param offset zero based index of the first result
	 * @param limit  max number of results
	 */
	List<Discussion> findDiscussions(DiscussionQuery query, long offset, long limit);

	/** total number of discussions matching the criteria */
	long countDiscussions(DiscussionQuery query);

	/**
	 * creates a discussion in the group.
	 *
	 * @throws java.util.NoSuchElementException if the group does not exist
	 */
	Discussion createDiscussion(String groupId, String title, String markdown, DiscussionUser author);

	/**
	 * updates title and markdown of an existing discussion. Only allowed while the
	 * discussion has no responses.
	 *
	 * @throws java.util.NoSuchElementException if the discussion does not exist
	 * @throws IllegalStateException            if the discussion has responses
	 */
	Discussion updateDiscussion(String discussionId, String title, String markdown);

	/**
	 * adds a response to the discussion.
	 *
	 * @throws java.util.NoSuchElementException if the discussion does not exist
	 */
	DiscussionResponse addResponse(String discussionId, String markdown, DiscussionUser author);

	/**
	 * closes or reopens a discussion.
	 *
	 * @throws java.util.NoSuchElementException if the discussion does not exist
	 */
	Discussion setDiscussionStatus(String discussionId, io.demo.discussion.model.DiscussionStatus status);

	/**
	 * ids of the discussions where the user (application id, see
	 * {@link DiscussionUser#getKbeeid()}) wrote at least one response.
	 */
	java.util.Set<String> getDiscussionIdsWithResponsesBy(String userId);

	/**
	 * Maps contents (discussions or responses) to the ids of their discussions.
	 * Unknown ids are ignored.
	 */
	java.util.Set<String> getDiscussionIdsOfContents(java.util.Collection<String> contentIds);

	/* ------------------------------------------------------------------ */
	/* Moderation                                                          */
	/* ------------------------------------------------------------------ */

	/**
	 * soft delete of the discussion and of all its responses.
	 *
	 * @throws java.util.NoSuchElementException if the discussion does not exist
	 */
	void deleteDiscussion(String discussionId);

	/** soft delete of a response */
	void deleteResponse(String responseId);

	/** closes the discussion with reason DUPLICATE, storing the cause */
	Discussion markDuplicate(String discussionId, String cause);

	/**
	 * marks the response as not appropriate: its text is replaced by the cause and
	 * the author of the response is notified.
	 */
	DiscussionResponse markResponseNotAppropriate(String responseId, String cause);

	/** a user reports a discussion: the administrators of its group are notified */
	void reportDiscussion(String discussionId, DiscussionUser reporter, String cause);

	/** a user reports a response: the administrators of its group are notified */
	void reportResponse(String responseId, DiscussionUser reporter, String cause);
}
