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
}
