package io.demo.service;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import io.demo.model.TokenUsage;
import tools.jackson.databind.JsonNode;

/**
 * OpenAI organization usage API (requires an <b>admin key</b>):
 * <ul>
 * <li>{@code GET /organization/usage/completions} -> tokens per project and
 * day</li>
 * <li>{@code GET /organization/costs} -> USD per project and day</li>
 * <li>{@code GET /organization/projects} -> project names</li>
 * </ul>
 * The "key name" stored is the OpenAI project name (the costs API cannot be
 * grouped by api key).
 */
@Component
public class OpenAITokenUsageProvider implements TokenUsageProvider {

	private final Settings settings;

	public OpenAITokenUsageProvider(Settings settings) {
		this.settings = settings;
	}

	@Override
	public String getProviderId() {
		return TokenUsage.PROVIDER_OPENAI;
	}

	@Override
	public boolean isEnabled() {
		String k = settings.getTokenUsageOpenAIKey();
		return k != null && !k.isBlank();
	}

	@Override
	public List<TokenUsage> collect(OffsetDateTime from, OffsetDateTime to) throws Exception {

		String base = settings.getTokenUsageOpenAIBaseUrl();
		String key = settings.getTokenUsageOpenAIKey();

		Map<String, String> projectNames = loadProjects(base, key);

		/** key: dayStartEpoch|projectId */
		Map<String, TokenUsage> rows = new LinkedHashMap<>();

		// tokens
		String page = null;
		do {
			Map<String, String> p = baseParams(from, to);
			p.put("group_by", "project_id");
			if (page != null)
				p.put("page", page);
			JsonNode root = TokenUsageHttp.get(base + "/organization/usage/completions", p, key);
			for (JsonNode bucket : root.path("data")) {
				long start = bucket.path("start_time").asLong();
				for (JsonNode r : bucket.path("results")) {
					TokenUsage u = row(rows, start, r.path("project_id").asString(""), projectNames);
					long tokens = r.path("input_tokens").asLong() + r.path("output_tokens").asLong();
					u.setTotalTokens((int) Math.min(Integer.MAX_VALUE, u.getTotalTokens() + tokens));
				}
			}
			page = root.path("has_more").asBoolean(false) ? root.path("next_page").asString(null) : null;
		} while (page != null);

		// costs (USD)
		page = null;
		do {
			Map<String, String> p = baseParams(from, to);
			p.put("group_by", "project_id");
			if (page != null)
				p.put("page", page);
			JsonNode root = TokenUsageHttp.get(base + "/organization/costs", p, key);
			for (JsonNode bucket : root.path("data")) {
				long start = bucket.path("start_time").asLong();
				for (JsonNode r : bucket.path("results")) {
					TokenUsage u = row(rows, start, r.path("project_id").asString(""), projectNames);
					u.setTotalSpent(u.getTotalSpent() + r.path("amount").path("value").asDouble(0));
				}
			}
			page = root.path("has_more").asBoolean(false) ? root.path("next_page").asString(null) : null;
		} while (page != null);

		return new ArrayList<>(rows.values());
	}

	private Map<String, String> baseParams(OffsetDateTime from, OffsetDateTime to) {
		Map<String, String> p = new LinkedHashMap<>();
		p.put("start_time", String.valueOf(from.toEpochSecond()));
		p.put("end_time", String.valueOf(to.toEpochSecond()));
		p.put("bucket_width", "1d");
		p.put("limit", "31");

		// optional filter: comma-separated project ids (tokenusage.openai.projectid)
		String projectId = settings.getTokenUsageOpenAIProjectId();
		if (projectId != null && !projectId.isBlank())
			p.put("project_ids[]", projectId.trim());

		return p;
	}

	private TokenUsage row(Map<String, TokenUsage> rows, long startEpoch, String projectId, Map<String, String> names) {
		return rows.computeIfAbsent(startEpoch + "|" + projectId, k -> {
			OffsetDateTime f = OffsetDateTime.ofInstant(Instant.ofEpochSecond(startEpoch), ZoneOffset.UTC);
			TokenUsage u = new TokenUsage();
			u.setProviderId(getProviderId());
			u.setProviderKeyName(projectId.isEmpty() ? "default" : names.getOrDefault(projectId, projectId));
			u.setFrom(f);
			u.setTo(f.plusDays(1));
			u.setTotalTokens(0);
			u.setTotalSpent(0.0);
			return u;
		});
	}

	private Map<String, String> loadProjects(String base, String key) {
		Map<String, String> names = new HashMap<>();
		try {
			JsonNode root = TokenUsageHttp.get(base + "/organization/projects", Map.of("limit", "100"), key);
			for (JsonNode p : root.path("data"))
				names.put(p.path("id").asString(""), p.path("name").asString(""));
		} catch (Exception e) {
			// names are cosmetic: fall back to the project id
		}
		return names;
	}
}
