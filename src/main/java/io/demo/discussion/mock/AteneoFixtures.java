package io.demo.discussion.mock;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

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

/**
 * Deterministic, in-memory fixtures for the Ateneo mock. Discussions and
 * responses are loaded from {@code ./mock-discussion/queries.json} (override
 * with the system property {@code ateneo.mock.queries}).
 */
public final class AteneoFixtures {

	public static final String[] GROUP_NAMES = { "Familia", "Laboral", "Penal", "Procesal" };
	public static final String QUERIES_FILE = "mock-discussion/queries.json";
	private static final OffsetDateTime BASE = OffsetDateTime.of(2026, 3, 2, 9, 0, 0, 0, ZoneOffset.ofHours(-3));

	private final Map<String, DiscussionGroup> groups = new LinkedHashMap<>();
	private final Map<String, Discussion> discussions = new LinkedHashMap<>();
	private final Map<String, DiscussionResponse> responses = new LinkedHashMap<>();
	private final List<DiscussionUser> users = new ArrayList<>();
	private final Map<String, DiscussionUser> usersByName = new LinkedHashMap<>();

	private AteneoFixtures() {
	}

	public static AteneoFixtures build() {
		AteneoFixtures f = new AteneoFixtures();
		f.generate();
		return f;
	}

	public Map<String, DiscussionGroup> groups() {
		return Collections.unmodifiableMap(groups);
	}

	public Map<String, Discussion> discussions() {
		return Collections.unmodifiableMap(discussions);
	}

	public Map<String, DiscussionResponse> responses() {
		return Collections.unmodifiableMap(responses);
	}

	public List<DiscussionUser> users() {
		return Collections.unmodifiableList(users);
	}

	/* ------------------------------------------------------------------ */

	private JsonNode loadQueries() {
		ObjectMapper mapper = new ObjectMapper();
		try {
			Path p = Paths.get(System.getProperty("ateneo.mock.queries", QUERIES_FILE));
			if (Files.isReadable(p))
				return mapper.readTree(p.toFile());
			try (InputStream in = AteneoFixtures.class.getClassLoader().getResourceAsStream(QUERIES_FILE)) {
				if (in != null)
					return mapper.readTree(in);
			}
		} catch (IOException e) {
			throw new IllegalStateException("Cannot read mock queries file: " + QUERIES_FILE, e);
		}
		throw new IllegalStateException("Mock queries file not found: " + QUERIES_FILE);
	}

	private DiscussionUser user(String name) {
		DiscussionUser u = usersByName.get(name);
		if (u == null) {
			u = new DiscussionUser(String.format("mock-user-%02d", usersByName.size() + 1), name);
			usersByName.put(name, u);
			users.add(u);
		}
		return u;
	}

	private void generate() {

		JsonNode queries = loadQueries();

		// users, in order of appearance
		for (JsonNode q : queries) {
			user(q.path("usuarioPregunta").asText());
			for (JsonNode r : q.path("respuestas"))
				user(r.path("usuarioRespuesta").asText());
		}

		List<DiscussionGroup> groupList = new ArrayList<>();
		for (int g = 0; g < GROUP_NAMES.length; g++) {

			String gid = "mock-group-" + (g + 1);

			DiscussionGroup group = new DiscussionGroup();
			group.setKbeeid(gid);
			group.setName(GROUP_NAMES[g]);
			group.setDescription("Grupo de discusión ficticio: " + GROUP_NAMES[g]);
			group.setActive(true);
			group.setMemberGroupId("mock-sg-members-" + (g + 1));
			group.setAdminGroupId("mock-sg-admins-" + (g + 1));

			// every user is a member of every group; one user is administrator
			for (DiscussionUser u : users)
				group.getMembers().add(u.copy());
			if (!users.isEmpty())
				group.getAdministrators().add(users.get((3 * g) % users.size()).copy());
			groups.put(gid, group);
			groupList.add(group);
		}

		int[] perGroup = new int[GROUP_NAMES.length];
		int i = 0;
		for (JsonNode q : queries) {
			int g = groupIndex(q.path("grupo").asText(null), i);
			int d = perGroup[g]++;
			addDiscussion(q, i, g, d, groupList.get(g), "mock-disc-" + (g + 1) + "-1");
			i++;
		}
	}

	/**
	 * resolves the group index by name (case-insensitive); falls back to
	 * round-robin when missing/unknown
	 */
	private int groupIndex(String name, int fallbackIndex) {
		if (name != null) {
			for (int g = 0; g < GROUP_NAMES.length; g++)
				if (GROUP_NAMES[g].equalsIgnoreCase(name.trim()))
					return g;
		}
		return fallbackIndex % GROUP_NAMES.length;
	}

	private void addDiscussion(JsonNode q, int index, int g, int d, DiscussionGroup group, String firstDiscussionId) {

		String gid = group.getKbeeid();
		String did = "mock-disc-" + (g + 1) + "-" + (d + 1);
		OffsetDateTime created = BASE.plusDays(g * 10L + d * 3L);

		Discussion disc = new Discussion();
		disc.setKbeeid(did);
		disc.setTitle(q.path("tituloPregunta").asText());
		disc.setAuthor(user(q.path("usuarioPregunta").asText()).copy());
		disc.setCreatedAt(created);
		disc.setUpdatedAt(created);
		disc.setGroup(group.copy());
		disc.setMarkdown(q.path("textoPregunta").asText());
		addBody(disc);
		if (index == 0) {
			attach(disc, "informe.pdf", "application/pdf", 120_000L);
			attach(disc, "audio.mp3", "audio/mpeg", 900_000L);
			attach(disc, "video.mp4", "video/mp4", 5_000_000L);
			attach(disc, "imagen.png", "image/png", 30_000L);
		}
		if (d == 1)
			disc.getReferences().add(new DiscussionReference(firstDiscussionId, "Consulta relacionada (simulada)", ReferenceType.DISCUSSION, null));

		OffsetDateTime last = created;
		List<DiscussionResponse> list = new ArrayList<>();
		int r = 0;
		for (JsonNode rn : q.path("respuestas")) {
			String rid = "mock-resp-" + (g + 1) + "-" + (d + 1) + "-" + (r + 1);
			OffsetDateTime rc = created.plusHours((r + 1) * 5L);
			DiscussionResponse resp = new DiscussionResponse();
			resp.setKbeeid(rid);
			resp.setTitle("Respuesta " + (r + 1));
			resp.setAuthor(user(rn.path("usuarioRespuesta").asText()).copy());
			resp.setCreatedAt(rc);
			resp.setUpdatedAt(rc);
			resp.setDiscussionId(did);
			resp.setDiscussionGroupId(gid);
			if (r >= 2 && r % 2 == 0)
				resp.setReplyToId(list.get(r - 1).getKbeeid());
			resp.setMarkdown(rn.path("textoRespuesta").asText());
			addBody(resp);
			list.add(resp);
			responses.put(rid, resp);
			last = rc;
			r++;
		}
		disc.getResponses().addAll(list);

		boolean closed = index % 4 == 3;
		disc.setStatus(closed ? DiscussionStatus.CLOSED : DiscussionStatus.OPEN);
		OffsetDateTime lastActivity = last;
		if (closed) {
			disc.setCloseReason(DiscussionCloseReason.RESOLVED);
			OffsetDateTime closedAt = last.plusHours(2);
			disc.setClosedAt(closedAt);
			disc.setUpdatedAt(closedAt);
			lastActivity = closedAt;
		}
		disc.setLastActivityAt(lastActivity);
		discussions.put(did, disc);
	}

	private void addBody(DiscussionPost post) {
		String id = post.getKbeeid() + "-body";
		post.getResources().add(new DiscussionResource(id, post.getKbeeid() + ".md", "text/markdown", "mock://ateneo/resources/" + id, (long) post.getMarkdown().getBytes(StandardCharsets.UTF_8).length, ResourceRole.BODY));
	}

	private void attach(DiscussionPost post, String fileName, String contentType, long size) {
		String id = post.getKbeeid() + "-att-" + (post.getResources().size());
		post.getResources().add(new DiscussionResource(id, fileName, contentType, "mock://ateneo/resources/" + id, size, ResourceRole.ATTACHMENT));
	}
}
