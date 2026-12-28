package io.demo.discussion.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import io.demo.discussion.mock.AteneoFixtures;
import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionResponse;
import io.demo.discussion.model.DiscussionStatus;
import io.demo.discussion.model.DiscussionUser;

/**
 * In-memory implementation with simulated data. Only active with the "mock"
 * profile (the default implementation is {@link PostgresDiscussionDataService}).
 * Every returned object is a defensive copy, so callers cannot alter the
 * reference data. Groups, discussions and responses are kept in mutable maps
 * (initialized from the fixtures), so they can be created/edited.
 */
@Service
@Profile("mock")
public class MockDiscussionDataService implements DiscussionDataService {

	private final AteneoFixtures fixtures = AteneoFixtures.build();

	private final Map<String, DiscussionGroup> groups = new LinkedHashMap<>();
	private final Map<String, Discussion> discussions = new LinkedHashMap<>();
	private final Map<String, DiscussionResponse> responses = new LinkedHashMap<>();

	public MockDiscussionDataService() {
		fixtures.groups().values().forEach(g -> groups.put(g.getKbeeid(), g.copy()));
		fixtures.discussions().values().forEach(d -> {
			Discussion c = d.copy(true);
			// simulated votes
			c.setUpvotes(Math.abs(c.getKbeeid().hashCode()) % 13);
			discussions.put(c.getKbeeid(), c);
		});
		fixtures.responses().values().forEach(r -> responses.put(r.getKbeeid(), r.copy()));
	}

	@Override
	public synchronized List<DiscussionGroup> getDiscussionGroups() {
		return groups.values().stream().map(DiscussionGroup::copy).toList();
	}

	@Override
	public synchronized Optional<DiscussionGroup> getDiscussionGroup(String groupId) {
		return Optional.ofNullable(groupId == null ? null : groups.get(groupId)).map(DiscussionGroup::copy);
	}

	@Override
	public synchronized List<Discussion> getDiscussions(String groupId) {
		if (groupId == null)
			return List.of();
		return getDiscussions(List.of(groupId));
	}

	@Override
	public synchronized List<Discussion> getDiscussions(List<String> groupIds) {
		if (groupIds == null || groupIds.isEmpty())
			return List.of();
		Set<String> ids = Set.copyOf(groupIds);
		return discussions.values().stream()
				.filter(d -> d.getGroup() != null && ids.contains(d.getGroup().getKbeeid()))
				.sorted(Comparator.comparing(Discussion::getLastActivityAt).reversed().thenComparing(Discussion::getKbeeid))
				.map(d -> d.copy(false))
				.toList();
	}

	@Override
	public synchronized Optional<Discussion> getDiscussion(String discussionId) {
		return Optional.ofNullable(discussionId == null ? null : discussions.get(discussionId)).map(d -> d.copy(true));
	}

	@Override
	public synchronized List<DiscussionResponse> getResponses(String discussionId) {
		if (discussionId == null)
			return List.of();
		return responses.values().stream()
				.filter(r -> discussionId.equals(r.getDiscussionId()))
				.sorted(Comparator.comparing(DiscussionResponse::getCreatedAt).thenComparing(DiscussionResponse::getKbeeid))
				.map(DiscussionResponse::copy)
				.toList();
	}

	@Override
	public synchronized Optional<DiscussionResponse> getResponse(String responseId) {
		return Optional.ofNullable(responseId == null ? null : responses.get(responseId)).map(DiscussionResponse::copy);
	}

	@Override
	public synchronized String getMarkdown(String contentId) {
		if (contentId != null) {
			Discussion d = discussions.get(contentId);
			if (d != null)
				return d.getMarkdown();
			DiscussionResponse r = responses.get(contentId);
			if (r != null)
				return r.getMarkdown();
		}
		throw new NoSuchElementException("Content not found -> " + contentId);
	}

	/* ------------------------------------------------------------------ */
	/* Groups administration */
	/* ------------------------------------------------------------------ */

	@Override
	public synchronized DiscussionGroup createDiscussionGroup(String name) {
		DiscussionGroup g = new DiscussionGroup();
		g.setKbeeid("mock-group-" + UUID.randomUUID());
		g.setName(name);
		g.setActive(true);
		groups.put(g.getKbeeid(), g);
		return g.copy();
	}

	@Override
	public synchronized DiscussionGroup saveDiscussionGroup(DiscussionGroup group) {
		DiscussionGroup g = getGroupOrThrow(group == null ? null : group.getKbeeid());
		g.setName(group.getName());
		g.setDescription(group.getDescription());
		g.setActive(group.isActive());
		return g.copy();
	}

	@Override
	public List<DiscussionUser> getUsers() {
		List<DiscussionUser> list = new ArrayList<>();
		fixtures.users().forEach(u -> list.add(u.copy()));
		return list;
	}

	@Override
	public synchronized DiscussionGroup addMember(String groupId, String userId) {
		DiscussionGroup g = getGroupOrThrow(groupId);
		DiscussionUser user = fixtures.users().stream().filter(u -> u.getKbeeid().equals(userId)).findFirst()
				.orElseThrow(() -> new NoSuchElementException("User not found -> " + userId));
		if (g.getMembers().stream().noneMatch(u -> u.getKbeeid().equals(userId)))
			g.getMembers().add(user.copy());
		return g.copy();
	}

	@Override
	public synchronized DiscussionGroup removeMember(String groupId, String userId) {
		DiscussionGroup g = getGroupOrThrow(groupId);
		g.getMembers().removeIf(u -> u.getKbeeid().equals(userId));
		g.getAdministrators().removeIf(u -> u.getKbeeid().equals(userId));
		return g.copy();
	}

	@Override
	public synchronized DiscussionGroup addAdministrator(String groupId, String userId) {
		DiscussionGroup g = getGroupOrThrow(groupId);
		DiscussionUser user = fixtures.users().stream().filter(u -> u.getKbeeid().equals(userId)).findFirst()
				.orElseThrow(() -> new NoSuchElementException("User not found -> " + userId));
		if (g.getAdministrators().stream().noneMatch(u -> u.getKbeeid().equals(userId)))
			g.getAdministrators().add(user.copy());
		return g.copy();
	}

	@Override
	public synchronized DiscussionGroup removeAdministrator(String groupId, String userId) {
		DiscussionGroup g = getGroupOrThrow(groupId);
		boolean isAdmin = g.getAdministrators().stream().anyMatch(u -> u.getKbeeid().equals(userId));
		if (isAdmin && g.getAdministrators().size() <= 1)
			throw new IllegalStateException("The last administrator of the group can not be removed");
		g.getAdministrators().removeIf(u -> u.getKbeeid().equals(userId));
		return g.copy();
	}

	/* ------------------------------------------------------------------ */
	/* Messages */
	/* ------------------------------------------------------------------ */

	@Override
	public DiscussionUser resolveUser(String username, String displayName) {
		if (username != null) {
			Optional<DiscussionUser> o = fixtures.users().stream()
					.filter(u -> username.equalsIgnoreCase(u.getKbeeid()) || username.equalsIgnoreCase(u.getDisplayName()))
					.findFirst();
			if (o.isPresent())
				return o.get().copy();
		}
		return new DiscussionUser(username, displayName != null ? displayName : username);
	}

	@Override
	public synchronized List<DiscussionGroup> getUserGroups(String username) {
		List<DiscussionGroup> mine = groups.values().stream()
				.filter(DiscussionGroup::isActive)
				.filter(g -> username != null && g.getMembers().stream()
						.anyMatch(u -> username.equalsIgnoreCase(u.getKbeeid()) || username.equalsIgnoreCase(u.getDisplayName())))
				.map(DiscussionGroup::copy)
				.toList();
		if (!mine.isEmpty())
			return mine;
		// MOCK: application users are not mapped to the simulated users -> all active groups
		return groups.values().stream().filter(DiscussionGroup::isActive).map(DiscussionGroup::copy).toList();
	}

	@Override
	public synchronized Discussion createDiscussion(String groupId, String title, String markdown, DiscussionUser author) {
		DiscussionGroup g = getGroupOrThrow(groupId);
		OffsetDateTime now = OffsetDateTime.now();
		Discussion d = new Discussion();
		d.setKbeeid("mock-disc-" + UUID.randomUUID());
		d.setTitle(title);
		d.setMarkdown(markdown == null ? "" : markdown);
		d.setAuthor(author == null ? null : author.copy());
		d.setCreatedAt(now);
		d.setUpdatedAt(now);
		d.setLastActivityAt(now);
		d.setStatus(DiscussionStatus.OPEN);
		d.setGroup(g.copy());
		discussions.put(d.getKbeeid(), d);
		return d.copy(true);
	}

	@Override
	public synchronized Discussion updateDiscussion(String discussionId, String title, String markdown) {
		Discussion d = discussionId == null ? null : discussions.get(discussionId);
		if (d == null)
			throw new NoSuchElementException("Discussion not found -> " + discussionId);
		if (!d.getResponses().isEmpty())
			throw new IllegalStateException("Discussion has responses -> " + discussionId);
		d.setTitle(title);
		d.setMarkdown(markdown == null ? "" : markdown);
		d.setUpdatedAt(OffsetDateTime.now());
		return d.copy(true);
	}

	@Override
	public synchronized DiscussionResponse addResponse(String discussionId, String markdown, DiscussionUser author) {
		Discussion d = discussionId == null ? null : discussions.get(discussionId);
		if (d == null)
			throw new NoSuchElementException("Discussion not found -> " + discussionId);
		OffsetDateTime now = OffsetDateTime.now();
		DiscussionResponse r = new DiscussionResponse();
		r.setKbeeid("mock-resp-" + UUID.randomUUID());
		r.setTitle("");
		r.setMarkdown(markdown == null ? "" : markdown);
		r.setAuthor(author == null ? null : author.copy());
		r.setCreatedAt(now);
		r.setUpdatedAt(now);
		r.setDiscussionId(d.getKbeeid());
		r.setDiscussionGroupId(d.getGroup() != null ? d.getGroup().getKbeeid() : null);
		responses.put(r.getKbeeid(), r);
		d.getResponses().add(r.copy());
		d.setLastActivityAt(now);
		d.setUpdatedAt(now);
		return r.copy();
	}

	@Override
	public synchronized Discussion setDiscussionStatus(String discussionId, DiscussionStatus status) {
		Discussion d = discussionId == null ? null : discussions.get(discussionId);
		if (d == null)
			throw new NoSuchElementException("Discussion not found -> " + discussionId);
		d.setStatus(status == null ? DiscussionStatus.OPEN : status);
		d.setUpdatedAt(OffsetDateTime.now());
		return d.copy(true);
	}

	@Override
	public synchronized void deleteDiscussion(String discussionId) {
		Discussion d = discussionId == null ? null : discussions.remove(discussionId);
		if (d == null)
			throw new NoSuchElementException("Discussion not found -> " + discussionId);
		responses.values().removeIf(r -> discussionId.equals(r.getDiscussionId()));
	}

	@Override
	public synchronized void deleteResponse(String responseId) {
		DiscussionResponse r = responseId == null ? null : responses.remove(responseId);
		if (r == null)
			throw new NoSuchElementException("Response not found -> " + responseId);
		Discussion d = discussions.get(r.getDiscussionId());
		if (d != null)
			d.getResponses().removeIf(x -> responseId.equals(x.getKbeeid()));
	}

	@Override
	public synchronized Discussion markDuplicate(String discussionId, String cause) {
		Discussion d = discussionId == null ? null : discussions.get(discussionId);
		if (d == null)
			throw new NoSuchElementException("Discussion not found -> " + discussionId);
		d.setStatus(DiscussionStatus.CLOSED);
		d.setCloseReason(io.demo.discussion.model.DiscussionCloseReason.DUPLICATE);
		d.setClosedAt(OffsetDateTime.now());
		d.setDuplicateCause(cause);
		return d.copy(true);
	}

	@Override
	public synchronized DiscussionResponse markResponseNotAppropriate(String responseId, String cause) {
		DiscussionResponse r = responseId == null ? null : responses.get(responseId);
		if (r == null)
			throw new NoSuchElementException("Response not found -> " + responseId);
		r.setInappropriateCause(cause == null || cause.isBlank() ? "-" : cause);
		Discussion d = discussions.get(r.getDiscussionId());
		if (d != null)
			d.getResponses().stream().filter(x -> responseId.equals(x.getKbeeid())).forEach(x -> x.setInappropriateCause(r.getInappropriateCause()));
		return r.copy();
	}

	@Override
	public void reportDiscussion(String discussionId, DiscussionUser reporter, String cause) {
		// mock: nothing to notify
	}

	@Override
	public void reportResponse(String responseId, DiscussionUser reporter, String cause) {
		// mock: nothing to notify
	}

	@Override
	public synchronized Set<String> getDiscussionIdsWithResponsesBy(String userId) {
		Set<String> ids = new java.util.LinkedHashSet<>();
		if (userId == null)
			return ids;
		responses.values().stream().filter(r -> r.getAuthor() != null && userId.equals(r.getAuthor().getKbeeid())).forEach(r -> ids.add(r.getDiscussionId()));
		return ids;
	}

	@Override
	public synchronized Set<String> getDiscussionIdsOfContents(java.util.Collection<String> contentIds) {
		Set<String> ids = new java.util.LinkedHashSet<>();
		if (contentIds == null)
			return ids;
		for (String id : contentIds) {
			if (discussions.containsKey(id))
				ids.add(id);
			else if (responses.containsKey(id))
				ids.add(responses.get(id).getDiscussionId());
		}
		return ids;
	}

	private DiscussionGroup getGroupOrThrow(String groupId) {
		DiscussionGroup g = (groupId == null) ? null : groups.get(groupId);
		if (g == null)
			throw new NoSuchElementException("Group not found -> " + groupId);
		return g;
	}

	@Override
	public synchronized List<Discussion> findDiscussions(DiscussionQuery query, long offset, long limit) {
		return matching(query).stream().skip(Math.max(0, offset)).limit(Math.max(0, limit)).map(d -> d.copy(false)).toList();
	}

	@Override
	public synchronized long countDiscussions(DiscussionQuery query) {
		return matching(query).size();
	}

	/** filtered and sorted (not copies) */
	private List<Discussion> matching(DiscussionQuery q) {
		if (q == null || q.getGroupIds().isEmpty())
			return List.of();
		Set<String> groupIds = Set.copyOf(q.getGroupIds());
		final String s = q.hasSearch() ? q.getSearch().trim().toLowerCase(java.util.Locale.ROOT) : null;
		final String userId = q.getUserId();
		final Set<String> responded = q.getMyContent() == DiscussionQuery.MyContent.MY_RESPONSES ? getDiscussionIdsWithResponsesBy(userId) : Set.of();

		Comparator<Discussion> c;
		switch (q.getSort()) {
		case DATE_CREATED:
			c = Comparator.comparing(Discussion::getCreatedAt, Comparator.nullsFirst(Comparator.<OffsetDateTime>naturalOrder())).reversed();
			break;
		case MOST_RESPONSES:
			c = Comparator.comparingInt(Discussion::getResponseCount).reversed();
			break;
		case MOST_VOTES:
			c = Comparator.comparingInt(Discussion::getUpvotes).reversed();
			break;
		case LATEST_ACTIVITY:
		default:
			c = Comparator.comparing(Discussion::getLastActivityAt, Comparator.nullsFirst(Comparator.<OffsetDateTime>naturalOrder())).reversed();
			break;
		}
		c = c.thenComparing(Discussion::getKbeeid);

		return discussions.values().stream().filter(d -> d.getGroup() != null && groupIds.contains(d.getGroup().getKbeeid()))
				.filter(d -> s == null || (d.getTitle() != null && d.getTitle().toLowerCase(java.util.Locale.ROOT).contains(s)))
				.filter(d -> q.getStatus() == DiscussionQuery.StatusFilter.ALL || d.getStatus() == DiscussionStatus.valueOf(q.getStatus().name()))
				.filter(d -> {
					switch (q.getMyContent()) {
					case MY_POSTS:
						return userId != null && d.getAuthor() != null && userId.equals(d.getAuthor().getKbeeid());
					case MY_RESPONSES:
						return responded.contains(d.getKbeeid());
					case MY_STARRED:
						return false; // mock: no upvote data
					default:
						return true;
					}
				}).sorted(c).toList();
	}
}
