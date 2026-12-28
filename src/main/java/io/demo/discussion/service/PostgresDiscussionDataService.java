package io.demo.discussion.service;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionCloseReason;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionPost;
import io.demo.discussion.model.DiscussionReference;
import io.demo.discussion.model.DiscussionResource;
import io.demo.discussion.model.DiscussionResponse;
import io.demo.discussion.model.DiscussionStatus;
import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.model.ReferenceType;
import io.demo.discussion.model.ResourceRole;
import io.demo.model.DemoDBObject;
import io.demo.model.ObjectState;
import io.demo.model.User;
import io.demo.model.discussion.entity.PGDiscussionGroup;
import io.demo.model.discussion.entity.PGDiscussionGroupMember;
import io.demo.model.discussion.entity.PGDiscussionPost;
import io.demo.model.discussion.entity.PGDiscussionReference;
import io.demo.model.discussion.entity.PGDiscussionResource;
import io.demo.model.discussion.repository.PGDiscussionGroupMemberRepository;
import io.demo.model.discussion.repository.PGDiscussionGroupRepository;
import io.demo.model.discussion.repository.PGDiscussionPostRepository;
import io.demo.model.discussion.repository.PGDiscussionReferenceRepository;
import io.demo.model.discussion.repository.PGDiscussionResourceRepository;
import io.demo.model.social.model.ContentSocialSummary;
import io.demo.model.social.service.ContentSocialService;
import io.demo.model.social.service.SocialAuditSupport;
import io.demo.service.NotificationsService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.TypedQuery;

/**
 * PostgreSQL implementation of {@link DiscussionDataService}. TEMPORARY: it is
 * replaced by a KBEE Server API implementation when it is operational (the
 * application only depends on {@link DiscussionDataService}). Active unless the
 * "mock" profile is used.
 * <p>
 * Users are local ({@code users.id}); they are resolved through
 * {@link UserDirectory}. It does not implement authorization (see
 * {@link DiscussionAccessPolicy}). Every returned object is a copy: the persistent
 * entities never leave this class.
 * </p>
 */
@Service
@Profile("!mock")
@Transactional
public class PostgresDiscussionDataService implements DiscussionDataService {

	private final PGDiscussionGroupRepository groupRepo;
	private final PGDiscussionGroupMemberRepository memberRepo;
	private final PGDiscussionPostRepository postRepo;
	private final PGDiscussionResourceRepository resourceRepo;
	private final PGDiscussionReferenceRepository referenceRepo;
	private final UserDirectory userDirectory;
	private final ContentSocialService socialService;
	private final SocialAuditSupport audit;
	private final NotificationsService notificationsService;

	@PersistenceContext
	private EntityManager em;

	public PostgresDiscussionDataService(PGDiscussionGroupRepository groupRepo, PGDiscussionGroupMemberRepository memberRepo, PGDiscussionPostRepository postRepo,
			PGDiscussionResourceRepository resourceRepo, PGDiscussionReferenceRepository referenceRepo, UserDirectory userDirectory, ContentSocialService socialService,
			SocialAuditSupport audit, NotificationsService notificationsService) {
		this.notificationsService = notificationsService;
		this.groupRepo = groupRepo;
		this.memberRepo = memberRepo;
		this.postRepo = postRepo;
		this.resourceRepo = resourceRepo;
		this.referenceRepo = referenceRepo;
		this.userDirectory = userDirectory;
		this.socialService = socialService;
		this.audit = audit;
	}

	/* ------------------------------------------------------------------ */
	/* Reads */
	/* ------------------------------------------------------------------ */

	@Override
	@Transactional(readOnly = true)
	public List<DiscussionGroup> getDiscussionGroups() {
		return buildGroups(groupRepo.findAllByOrderByIdAsc());
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<DiscussionGroup> getDiscussionGroup(String groupId) {
		if (groupId == null)
			return Optional.empty();
		return groupRepo.findByKbeeid(groupId).map(g -> buildGroups(List.of(g)).get(0));
	}

	@Override
	@Transactional(readOnly = true)
	public List<Discussion> getDiscussions(String groupId) {
		if (groupId == null)
			return List.of();
		return getDiscussions(List.of(groupId));
	}

	@Override
	@Transactional(readOnly = true)
	public List<Discussion> getDiscussions(List<String> groupIds) {
		if (groupIds == null || groupIds.isEmpty())
			return List.of();
		Set<String> wanted = new HashSet<>(groupIds);
		List<Long> ids = groupRepo.findAllByOrderByIdAsc().stream().filter(g -> wanted.contains(g.getKbeeid())).map(PGDiscussionGroup::getId).toList();
		if (ids.isEmpty())
			return List.of();
		return buildDiscussions(postRepo.findDiscussions(ids), false);
	}

	@Override
	@Transactional(readOnly = true)
	public List<Discussion> findDiscussions(DiscussionQuery query, long offset, long limit) {
		if (query == null || limit <= 0)
			return List.of();
		TypedQuery<PGDiscussionPost> q = discussionQuery("select p", query, true, PGDiscussionPost.class);
		if (q == null)
			return List.of();
		q.setFirstResult((int) Math.max(0, offset));
		q.setMaxResults((int) limit);
		return buildDiscussions(q.getResultList(), false);
	}

	@Override
	@Transactional(readOnly = true)
	public long countDiscussions(DiscussionQuery query) {
		if (query == null)
			return 0;
		TypedQuery<Long> q = discussionQuery("select count(p)", query, false, Long.class);
		return q == null ? 0 : q.getSingleResult();
	}

	/**
	 * Builds the (filtered, optionally sorted) discussions query. All the work
	 * (search, status, my content, social data, sort) is done by the database.
	 *
	 * @return null if the criteria can not match anything
	 */
	private <R> TypedQuery<R> discussionQuery(String select, DiscussionQuery query, boolean sorted, Class<R> type) {

		Set<String> wanted = new HashSet<>(query.getGroupIds());
		List<Long> groupIds = groupRepo.findAllByOrderByIdAsc().stream().filter(g -> wanted.contains(g.getKbeeid())).map(PGDiscussionGroup::getId).toList();
		if (groupIds.isEmpty())
			return null;

		final String activeResponse = "r.kind = 'RESPONSE' and coalesce(r.deleted, false) = false";

		StringBuilder jpql = new StringBuilder(select);
		jpql.append(" from PGDiscussionPost p where p.kind = 'DISCUSSION' and coalesce(p.deleted, false) = false and p.groupId in :groupIds");
		Map<String, Object> params = new HashMap<>();
		params.put("groupIds", groupIds);

		if (query.hasSearch()) {
			String s = query.getSearch().trim().toLowerCase(java.util.Locale.ROOT).replace("!", "!!").replace("%", "!%").replace("_", "!_");
			jpql.append(" and lower(p.name) like :search escape '!'");
			params.put("search", "%" + s + "%");
		}

		if (query.getStatus() != DiscussionQuery.StatusFilter.ALL) {
			jpql.append(" and p.status = :status");
			params.put("status", query.getStatus().name());
		}

		if (query.getMyContent() != DiscussionQuery.MyContent.ALL) {

			Optional<DiscussionUser> u = query.getUserId() == null || query.getUserId().isBlank() ? Optional.empty() : userDirectory.findById(query.getUserId());
			if (u.isEmpty())
				return null;

			switch (query.getMyContent()) {
			case MY_POSTS:
				jpql.append(" and p.authorId = :me");
				params.put("me", u.get().getLocalId());
				break;
			case MY_RESPONSES:
				jpql.append(" and exists (select 1 from PGDiscussionPost r where " + activeResponse + " and r.discussionId = p.id and r.authorId = :me)");
				params.put("me", u.get().getLocalId());
				break;
			case MY_STARRED:
				// the discussion itself, or any of its responses, starred by the user
				jpql.append(" and exists (select 1 from ContentUpvote v where v.userId = :userId and (v.contentId = p.kbeeid or v.contentId in "
						+ "(select r.kbeeid from PGDiscussionPost r where " + activeResponse + " and r.discussionId = p.id)))");
				params.put("userId", query.getUserId());
				break;
			default:
				break;
			}
		}

		if (sorted) {
			jpql.append(" order by ");
			switch (query.getSort()) {
			case DATE_CREATED:
				jpql.append("p.created desc");
				break;
			case MOST_RESPONSES:
				jpql.append("(select count(r) from PGDiscussionPost r where " + activeResponse + " and r.discussionId = p.id) desc, coalesce(p.lastActivityAt, p.created) desc");
				break;
			case MOST_VOTES:
				jpql.append("(select count(v) from ContentUpvote v where v.contentId = p.kbeeid) desc, coalesce(p.lastActivityAt, p.created) desc");
				break;
			case LATEST_ACTIVITY:
			default:
				jpql.append("coalesce(p.lastActivityAt, p.created) desc");
				break;
			}
			jpql.append(", p.kbeeid asc");
		}

		TypedQuery<R> q = em.createQuery(jpql.toString(), type);
		params.forEach(q::setParameter);
		return q;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<Discussion> getDiscussion(String discussionId) {
		return findPost(discussionId, PGDiscussionPost.KIND_DISCUSSION).map(p -> buildDiscussions(List.of(p), true).get(0));
	}

	@Override
	@Transactional(readOnly = true)
	public List<DiscussionResponse> getResponses(String discussionId) {
		Optional<PGDiscussionPost> d = findPost(discussionId, PGDiscussionPost.KIND_DISCUSSION);
		if (d.isEmpty())
			return List.of();
		return buildResponses(postRepo.findResponses(d.get().getId()), d.get());
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<DiscussionResponse> getResponse(String responseId) {
		return findPost(responseId, PGDiscussionPost.KIND_RESPONSE).map(r -> {
			PGDiscussionPost d = postRepo.findById(r.getDiscussionId()).orElseThrow(() -> new NoSuchElementException("Discussion not found -> " + r.getDiscussionId()));
			return buildResponses(List.of(r), d).get(0);
		});
	}

	@Override
	@Transactional(readOnly = true)
	public String getMarkdown(String contentId) {
		if (contentId != null) {
			Optional<PGDiscussionPost> p = postRepo.findByKbeeid(contentId);
			if (p.isPresent())
				return p.get().getMarkdown() == null ? "" : p.get().getMarkdown();
		}
		throw new NoSuchElementException("Content not found -> " + contentId);
	}

	/* ------------------------------------------------------------------ */
	/* Groups administration */
	/* ------------------------------------------------------------------ */

	@Override
	public DiscussionGroup createDiscussionGroup(String name) {
		PGDiscussionGroup g = new PGDiscussionGroup();
		g.setKbeeid("pg-group-" + UUID.randomUUID());
		g.setName(name);
		g.setActive(true);
		stamp(g, null);
		g = groupRepo.save(g);

		// root is always member and administrator of a new group
		final PGDiscussionGroup saved = g;
		userDirectory.findByLocalId(audit.auditUserId(null)).ifPresent(root -> {
			PGDiscussionGroupMember m = memberOrCreate(saved, root);
			m.setAdmin(true);
			memberRepo.save(m);
		});
		return buildGroups(List.of(g)).get(0);
	}

	@Override
	public DiscussionGroup saveDiscussionGroup(DiscussionGroup group) {
		PGDiscussionGroup g = groupOrThrow(group == null ? null : group.getKbeeid());
		g.setName(group.getName());
		g.setDescription(group.getDescription());
		g.setActive(group.isActive());
		g = groupRepo.save(g);
		return buildGroups(List.of(g)).get(0);
	}

	@Override
	@Transactional(readOnly = true)
	public List<DiscussionUser> getUsers() {
		return userDirectory.listUsers();
	}

	@Override
	public DiscussionGroup addMember(String groupId, String userId) {
		PGDiscussionGroup g = groupOrThrow(groupId);
		DiscussionUser u = userOrThrow(userId);
		memberOrCreate(g, u);
		return buildGroups(List.of(g)).get(0);
	}

	@Override
	public DiscussionGroup removeMember(String groupId, String userId) {
		PGDiscussionGroup g = groupOrThrow(groupId);
		Optional<DiscussionUser> u = userDirectory.findById(userId);
		if (u.isPresent())
			memberRepo.deleteMember(g.getId(), u.get().getLocalId());
		return buildGroups(List.of(g)).get(0);
	}

	@Override
	public DiscussionGroup addAdministrator(String groupId, String userId) {
		PGDiscussionGroup g = groupOrThrow(groupId);
		DiscussionUser u = userOrThrow(userId);
		PGDiscussionGroupMember m = memberOrCreate(g, u);
		if (!m.isAdmin()) {
			m.setAdmin(true);
			memberRepo.save(m);
		}
		return buildGroups(List.of(g)).get(0);
	}

	@Override
	public DiscussionGroup removeAdministrator(String groupId, String userId) {
		PGDiscussionGroup g = groupOrThrow(groupId);
		Optional<DiscussionUser> u = userDirectory.findById(userId);
		if (u.isPresent()) {
			Optional<PGDiscussionGroupMember> m = memberRepo.findByGroupIdAndUserId(g.getId(), u.get().getLocalId());
			if (m.isPresent() && m.get().isAdmin()) {
				if (memberRepo.countAdmins(g.getId()) <= 1)
					throw new IllegalStateException("The last administrator of the group can not be removed");
				m.get().setAdmin(false);
				memberRepo.save(m.get());
			}
		}
		return buildGroups(List.of(g)).get(0);
	}

	/* ------------------------------------------------------------------ */
	/* Messages */
	/* ------------------------------------------------------------------ */

	@Override
	@Transactional(readOnly = true)
	public DiscussionUser resolveUser(String username, String displayName) {
		if (username != null) {
			Optional<DiscussionUser> u = userDirectory.findByLogin(username);
			if (u.isPresent())
				return u.get();
		}
		return new DiscussionUser(username, displayName != null ? displayName : username);
	}

	@Override
	@Transactional(readOnly = true)
	public List<DiscussionGroup> getUserGroups(String username) {
		Optional<DiscussionUser> u = userDirectory.findByLogin(username);
		if (u.isEmpty())
			return List.of();
		Set<Long> groupIds = memberRepo.findByUserId(u.get().getLocalId()).stream().map(PGDiscussionGroupMember::getGroupId).collect(Collectors.toSet());
		if (groupIds.isEmpty())
			return List.of();
		List<PGDiscussionGroup> groups = new ArrayList<>();
		groupRepo.findAllById(groupIds).forEach(g -> {
			if (g.isActive())
				groups.add(g);
		});
		groups.sort(Comparator.comparing(PGDiscussionGroup::getId));
		return buildGroups(groups);
	}

	@Override
	public Discussion createDiscussion(String groupId, String title, String markdown, DiscussionUser author) {
		PGDiscussionGroup g = groupOrThrow(groupId);
		DiscussionUser a = authorOrThrow(author);
		OffsetDateTime now = OffsetDateTime.now();
		PGDiscussionPost p = new PGDiscussionPost();
		p.setKbeeid("pg-disc-" + UUID.randomUUID());
		p.setKind(PGDiscussionPost.KIND_DISCUSSION);
		p.setName(title);
		p.setMarkdown(markdown == null ? "" : markdown);
		p.setAuthorId(a.getLocalId());
		p.setGroupId(g.getId());
		p.setStatus(DiscussionStatus.OPEN.name());
		p.setLastActivityAt(now);
		stamp(p, a.getLocalId());
		p = postRepo.save(p);
		return buildDiscussions(List.of(p), true).get(0);
	}

	@Override
	public Discussion updateDiscussion(String discussionId, String title, String markdown) {
		PGDiscussionPost p = discussionOrThrow(discussionId);
		if (postRepo.countResponses(p.getId()) > 0)
			throw new IllegalStateException("Discussion has responses -> " + discussionId);
		p.setName(title);
		p.setMarkdown(markdown == null ? "" : markdown);
		p = postRepo.save(p);
		return buildDiscussions(List.of(p), true).get(0);
	}

	@Override
	public DiscussionResponse addResponse(String discussionId, String markdown, DiscussionUser author) {
		PGDiscussionPost d = discussionOrThrow(discussionId);
		DiscussionUser a = authorOrThrow(author);
		PGDiscussionPost r = new PGDiscussionPost();
		r.setKbeeid("pg-resp-" + UUID.randomUUID());
		r.setKind(PGDiscussionPost.KIND_RESPONSE);
		r.setName("");
		r.setMarkdown(markdown == null ? "" : markdown);
		r.setAuthorId(a.getLocalId());
		r.setGroupId(d.getGroupId());
		r.setDiscussionId(d.getId());
		stamp(r, a.getLocalId());
		r = postRepo.save(r);
		d.setLastActivityAt(OffsetDateTime.now());
		postRepo.save(d);

		// notify the author of the discussion (published in this transaction)
		if (d.getAuthorId() != null && !d.getAuthorId().equals(r.getAuthorId()))
			notificationsService.publishResponse(d.getAuthorId(), d.getKbeeid(), r.getKbeeid(), snippet(r.getMarkdown()), r.getCreated());

		return buildResponses(List.of(r), d).get(0);
	}

	private static String snippet(String markdown) {
		if (markdown == null)
			return "";
		String s = markdown.replaceAll("\\s+", " ").trim();
		return s.length() <= 200 ? s : s.substring(0, 200) + "...";
	}

	@Override
	public Discussion setDiscussionStatus(String discussionId, DiscussionStatus status) {
		PGDiscussionPost p = discussionOrThrow(discussionId);
		DiscussionStatus s = status == null ? DiscussionStatus.OPEN : status;
		p.setStatus(s.name());
		if (s == DiscussionStatus.CLOSED) {
			if (p.getClosedAt() == null)
				p.setClosedAt(OffsetDateTime.now());
		} else {
			p.setClosedAt(null);
			p.setCloseReason(null);
		}
		p = postRepo.save(p);
		return buildDiscussions(List.of(p), true).get(0);
	}

	/* ------------------------------------------------------------------ */
	/* Moderation */
	/* ------------------------------------------------------------------ */

	@Override
	public void deleteDiscussion(String discussionId) {
		PGDiscussionPost d = discussionOrThrow(discussionId);
		// all its responses are deleted too
		for (PGDiscussionPost r : postRepo.findResponses(d.getId()))
			softDelete(r);
		softDelete(d);
	}

	@Override
	public void deleteResponse(String responseId) {
		softDelete(responseOrThrow(responseId));
	}

	private void softDelete(PGDiscussionPost p) {
		p.setDeleted(Boolean.TRUE);
		p.setDeletedAt(OffsetDateTime.now());
		postRepo.save(p);
	}

	@Override
	public Discussion markDuplicate(String discussionId, String cause) {
		PGDiscussionPost p = discussionOrThrow(discussionId);
		p.setStatus(DiscussionStatus.CLOSED.name());
		p.setCloseReason(DiscussionCloseReason.DUPLICATE.name());
		if (p.getClosedAt() == null)
			p.setClosedAt(OffsetDateTime.now());
		p.setDuplicateCause(cause);
		p = postRepo.save(p);
		return buildDiscussions(List.of(p), true).get(0);
	}

	@Override
	public DiscussionResponse markResponseNotAppropriate(String responseId, String cause) {
		final PGDiscussionPost found = responseOrThrow(responseId);
		PGDiscussionPost d = postRepo.findById(found.getDiscussionId()).orElseThrow(() -> new NoSuchElementException("Discussion not found -> " + found.getDiscussionId()));
		found.setInappropriateCause(cause == null || cause.isBlank() ? "-" : cause);
		PGDiscussionPost r = postRepo.save(found);
		notificationsService.publishInappropriate(r.getAuthorId(), d.getKbeeid(), r.getKbeeid(), cause);
		return buildResponses(List.of(r), d).get(0);
	}

	@Override
	public void reportDiscussion(String discussionId, DiscussionUser reporter, String cause) {
		PGDiscussionPost d = discussionOrThrow(discussionId);
		report(d, d.getKbeeid(), null, reporter, cause);
	}

	@Override
	public void reportResponse(String responseId, DiscussionUser reporter, String cause) {
		PGDiscussionPost r = responseOrThrow(responseId);
		PGDiscussionPost d = postRepo.findById(r.getDiscussionId()).orElseThrow(() -> new NoSuchElementException("Discussion not found -> " + r.getDiscussionId()));
		report(d, d.getKbeeid(), r.getKbeeid(), reporter, cause);
	}

	private void report(PGDiscussionPost discussion, String discussionKbeeid, String responseKbeeid, DiscussionUser reporter, String cause) {
		DiscussionUser rep = authorOrThrow(reporter);
		List<Long> adminIds = groupRepo.findById(discussion.getGroupId()).map(g -> buildGroups(List.of(g)).get(0).getAdministrators().stream().map(DiscussionUser::getLocalId).filter(id -> id != null).toList())
				.orElse(List.of());
		notificationsService.publishReport(rep.getLocalId(), adminIds, discussionKbeeid, responseKbeeid, cause);
	}

	private PGDiscussionPost responseOrThrow(String responseId) {
		return findPost(responseId, PGDiscussionPost.KIND_RESPONSE).orElseThrow(() -> new NoSuchElementException("Response not found -> " + responseId));
	}

	/* ------------------------------------------------------------------ */
	/* Lookup helpers */
	/* ------------------------------------------------------------------ */

	@Override
	@Transactional(readOnly = true)
	public Set<String> getDiscussionIdsWithResponsesBy(String userId) {
		Optional<DiscussionUser> u = userDirectory.findById(userId);
		if (u.isEmpty())
			return new HashSet<>();
		return new HashSet<>(postRepo.findDiscussionKbeeidsRespondedBy(u.get().getLocalId()));
	}

	@Override
	@Transactional(readOnly = true)
	public Set<String> getDiscussionIdsOfContents(Collection<String> contentIds) {
		Set<String> result = new HashSet<>();
		if (contentIds == null || contentIds.isEmpty())
			return result;
		Set<Long> discussionPkIds = new HashSet<>();
		for (PGDiscussionPost p : postRepo.findByKbeeidIn(contentIds)) {
			if (PGDiscussionPost.KIND_DISCUSSION.equals(p.getKind()))
				result.add(p.getKbeeid());
			else if (p.getDiscussionId() != null)
				discussionPkIds.add(p.getDiscussionId());
		}
		if (!discussionPkIds.isEmpty())
			postRepo.findAllById(discussionPkIds).forEach(d -> result.add(d.getKbeeid()));
		return result;
	}

	private Optional<PGDiscussionPost> findPost(String kbeeid, String kind) {
		if (kbeeid == null)
			return Optional.empty();
		return postRepo.findByKbeeid(kbeeid).filter(p -> kind.equals(p.getKind()) && !p.isDeleted());
	}

	private PGDiscussionGroup groupOrThrow(String groupId) {
		return (groupId == null ? Optional.<PGDiscussionGroup>empty() : groupRepo.findByKbeeid(groupId)).orElseThrow(() -> new NoSuchElementException("Group not found -> " + groupId));
	}

	private PGDiscussionPost discussionOrThrow(String discussionId) {
		return findPost(discussionId, PGDiscussionPost.KIND_DISCUSSION).orElseThrow(() -> new NoSuchElementException("Discussion not found -> " + discussionId));
	}

	private DiscussionUser userOrThrow(String userId) {
		return userDirectory.findById(userId).orElseThrow(() -> new NoSuchElementException("User not found -> " + userId));
	}

	/** the author must be a known local user (by local id or application id) */
	private DiscussionUser authorOrThrow(DiscussionUser author) {
		Optional<DiscussionUser> u = Optional.empty();
		if (author != null) {
			if (author.getLocalId() != null)
				u = userDirectory.findByLocalId(author.getLocalId());
			if (u.isEmpty())
				u = userDirectory.findById(author.getKbeeid());
		}
		return u.orElseThrow(() -> new IllegalArgumentException("Unknown author -> " + (author == null ? null : author.getKbeeid())));
	}

	private PGDiscussionGroupMember memberOrCreate(PGDiscussionGroup g, DiscussionUser u) {
		return memberRepo.findByGroupIdAndUserId(g.getId(), u.getLocalId()).orElseGet(() -> {
			PGDiscussionGroupMember m = new PGDiscussionGroupMember();
			m.setGroupId(g.getId());
			m.setUserId(u.getLocalId());
			m.setAdmin(false);
			stamp(m, null);
			return memberRepo.save(m);
		});
	}

	/** sets the mandatory audit fields; localUserId null -> local system user (root) */
	private <T extends DemoDBObject> T stamp(T e, Long localUserId) {
		long auditId = localUserId != null ? localUserId : audit.auditUserId(null);
		e.setLastModifiedUser(em.getReference(User.class, auditId));
		e.setState(ObjectState.EDITION);
		return e;
	}

	/* ------------------------------------------------------------------ */
	/* Mapping: entities -> in-memory classes (batch, no N+1) */
	/* ------------------------------------------------------------------ */

	private List<DiscussionGroup> buildGroups(Collection<PGDiscussionGroup> groups) {
		if (groups.isEmpty())
			return List.of();
		List<Long> ids = groups.stream().map(PGDiscussionGroup::getId).toList();
		Map<Long, List<PGDiscussionGroupMember>> byGroup = memberRepo.findByGroupIdIn(ids).stream().sorted(Comparator.comparing(PGDiscussionGroupMember::getId))
				.collect(Collectors.groupingBy(PGDiscussionGroupMember::getGroupId));
		Set<Long> userIds = byGroup.values().stream().flatMap(List::stream).map(PGDiscussionGroupMember::getUserId).collect(Collectors.toSet());
		Map<Long, DiscussionUser> users = userDirectory.findByLocalIds(userIds);

		List<DiscussionGroup> result = new ArrayList<>();
		for (PGDiscussionGroup g : groups) {
			DiscussionGroup d = new DiscussionGroup();
			d.setKbeeid(g.getKbeeid());
			d.setName(g.getName());
			d.setDescription(g.getDescription());
			d.setActive(g.isActive());
			d.setMemberGroupId(g.getMemberGroupId());
			d.setAdminGroupId(g.getAdminGroupId());
			for (PGDiscussionGroupMember m : byGroup.getOrDefault(g.getId(), List.of())) {
				DiscussionUser u = users.get(m.getUserId());
				if (u == null)
					continue;
				d.getMembers().add(u.copy());
				if (m.isAdmin())
					d.getAdministrators().add(u.copy());
			}
			d.getMembers().sort(DiscussionUser.BY_NAME);
			d.getAdministrators().sort(DiscussionUser.BY_NAME);
			result.add(d);
		}
		return result;
	}

	/** data shared by the posts being mapped */
	private static final class Ctx {
		Map<Long, DiscussionUser> users = new HashMap<>();
		Map<Long, List<DiscussionResource>> resources = new HashMap<>();
		Map<Long, List<DiscussionReference>> references = new HashMap<>();
		Map<String, ContentSocialSummary> social = new HashMap<>();
	}

	private Ctx context(Collection<PGDiscussionPost> posts) {
		Ctx c = new Ctx();
		if (posts.isEmpty())
			return c;
		List<Long> postIds = posts.stream().map(PGDiscussionPost::getId).toList();
		c.users = userDirectory.findByLocalIds(posts.stream().map(PGDiscussionPost::getAuthorId).collect(Collectors.toSet()));
		for (PGDiscussionResource r : resourceRepo.findByPostIdInOrderByIdAsc(postIds))
			c.resources.computeIfAbsent(r.getPostId(), k -> new ArrayList<>())
					.add(new DiscussionResource(r.getKbeeid(), r.getFileName(), r.getContentType(), r.getHref(), r.getSize(), ResourceRole.valueOf(r.getRole())));
		for (PGDiscussionReference r : referenceRepo.findByPostIdInOrderByIdAsc(postIds))
			c.references.computeIfAbsent(r.getPostId(), k -> new ArrayList<>()).add(new DiscussionReference(r.getTargetContentId(), r.getLabel(), ReferenceType.valueOf(r.getType()), r.getHref()));
		c.social = socialService.getSummaries(posts.stream().map(PGDiscussionPost::getKbeeid).toList(), null);
		return c;
	}

	private void fillPost(DiscussionPost t, PGDiscussionPost p, Ctx c, boolean markdown) {
		t.setKbeeid(p.getKbeeid());
		t.setTitle(p.getName());
		t.setMarkdown(markdown ? (p.getMarkdown() == null ? "" : p.getMarkdown()) : null);
		DiscussionUser a = c.users.get(p.getAuthorId());
		t.setAuthor(a != null ? a.copy() : new DiscussionUser(String.valueOf(p.getAuthorId()), String.valueOf(p.getAuthorId()), p.getAuthorId(), null));
		t.setCreatedAt(p.getCreated());
		t.setUpdatedAt(p.getLastModified());
		ContentSocialSummary s = c.social.get(p.getKbeeid());
		t.setUpvotes(s == null ? 0 : (int) s.getUpvoteCount());
		c.resources.getOrDefault(p.getId(), List.of()).forEach(r -> t.getResources().add(r.copy()));
		c.references.getOrDefault(p.getId(), List.of()).forEach(r -> t.getReferences().add(r.copy()));
	}

	private List<Discussion> buildDiscussions(List<PGDiscussionPost> posts, boolean detail) {
		if (posts.isEmpty())
			return List.of();

		Set<Long> groupIds = posts.stream().map(PGDiscussionPost::getGroupId).collect(Collectors.toSet());
		List<PGDiscussionGroup> groupEntities = new ArrayList<>();
		groupRepo.findAllById(groupIds).forEach(groupEntities::add);
		Map<Long, DiscussionGroup> groups = new HashMap<>();
		List<DiscussionGroup> built = buildGroups(groupEntities);
		for (int i = 0; i < groupEntities.size(); i++)
			groups.put(groupEntities.get(i).getId(), built.get(i));

		List<Long> postIds = posts.stream().map(PGDiscussionPost::getId).toList();
		Map<Long, Long> counts = new HashMap<>();
		for (Object[] row : postRepo.countResponses(postIds))
			counts.put((Long) row[0], (Long) row[1]);

		Ctx ctx = context(posts);

		List<Discussion> result = new ArrayList<>();
		for (PGDiscussionPost p : posts) {
			Discussion d = new Discussion();
			fillPost(d, p, ctx, detail);
			DiscussionGroup g = groups.get(p.getGroupId());
			d.setGroup(g == null ? null : g.copy());
			d.setStatus(p.getStatus() == null ? DiscussionStatus.OPEN : DiscussionStatus.valueOf(p.getStatus()));
			d.setCloseReason(p.getCloseReason() == null ? null : DiscussionCloseReason.valueOf(p.getCloseReason()));
			d.setClosedAt(p.getClosedAt());
			d.setLastActivityAt(p.getLastActivityAt() != null ? p.getLastActivityAt() : p.getCreated());
			d.setDuplicateOfId(p.getDuplicateOfId());
			d.setDuplicateCause(p.getDuplicateCause());
			d.setResponseCount(counts.getOrDefault(p.getId(), 0L).intValue());
			if (detail)
				d.getResponses().addAll(buildResponses(postRepo.findResponses(p.getId()), p));
			result.add(d);
		}
		return result;
	}

	/** @param discussion the discussion all the responses belong to */
	private List<DiscussionResponse> buildResponses(List<PGDiscussionPost> responses, PGDiscussionPost discussion) {
		if (responses.isEmpty())
			return List.of();
		String groupKbeeid = groupRepo.findById(discussion.getGroupId()).map(PGDiscussionGroup::getKbeeid).orElse(null);

		Map<Long, String> kbeeidById = new LinkedHashMap<>();
		responses.forEach(r -> kbeeidById.put(r.getId(), r.getKbeeid()));
		Set<Long> missing = responses.stream().map(PGDiscussionPost::getReplyToId).filter(id -> id != null && !kbeeidById.containsKey(id)).collect(Collectors.toSet());
		if (!missing.isEmpty())
			postRepo.findAllById(missing).forEach(r -> kbeeidById.put(r.getId(), r.getKbeeid()));

		Ctx ctx = context(responses);

		List<DiscussionResponse> result = new ArrayList<>();
		for (PGDiscussionPost p : responses) {
			DiscussionResponse r = new DiscussionResponse();
			fillPost(r, p, ctx, true);
			r.setDiscussionId(discussion.getKbeeid());
			r.setDiscussionGroupId(groupKbeeid);
			r.setReplyToId(p.getReplyToId() == null ? null : kbeeidById.get(p.getReplyToId()));
			r.setInappropriateCause(p.getInappropriateCause());
			result.add(r);
		}
		return result;
	}
}
