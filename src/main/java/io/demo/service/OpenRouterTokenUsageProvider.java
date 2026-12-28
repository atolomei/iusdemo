package io.demo.service;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Component;

import io.demo.Logger;
import io.demo.model.TokenUsage;
import tools.jackson.databind.JsonNode;

/**
 * OpenRouter Analytics API (requires a <b>management key</b>):
 * {@code POST /analytics/query} with metrics {@code tokens_total} and
 * {@code total_usage} (USD: credits + BYOK), grouped by {@code api_key_id} (the
 * response carries the key name) and by day (UTC). One row is stored per key and
 * day. The API returns history beyond the 30 days of the old {@code /activity}
 * endpoint.
 */
@Component
public class OpenRouterTokenUsageProvider implements TokenUsageProvider {

	static private Logger logger = Logger.getLogger(OpenRouterTokenUsageProvider.class.getName());

	private static final DateTimeFormatter ISO_SECONDS = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss'Z'");

	private final Settings settings;

	public OpenRouterTokenUsageProvider(Settings settings) {
		this.settings = settings;
	}

	@Override
	public String getProviderId() {
		return TokenUsage.PROVIDER_OPENROUTER;
	}

	@Override
	public boolean isEnabled() {
		String k = settings.getTokenUsageOpenRouterKey();
		return k != null && !k.isBlank();
	}

	@Override
	public List<TokenUsage> collect(OffsetDateTime from, OffsetDateTime to) throws Exception {

		String base = settings.getTokenUsageOpenRouterBaseUrl();
		String key = settings.getTokenUsageOpenRouterKey();

		String body = "{\"metrics\":[\"tokens_total\",\"total_usage\"]," + "\"dimensions\":[\"api_key_id\"]," + "\"granularity\":\"day\"," + "\"time_range\":{\"start\":\""
				+ ISO_SECONDS.format(from.withOffsetSameInstant(ZoneOffset.UTC)) + "\",\"end\":\"" + ISO_SECONDS.format(to.withOffsetSameInstant(ZoneOffset.UTC)) + "\"}," + "\"limit\":1000}";

		JsonNode root = TokenUsageHttp.postJson(base + "/analytics/query", body, key);
		JsonNode data = root.path("data");

		if (data.path("metadata").path("truncated").asBoolean(false))
			logger.warn("OpenRouter analytics result truncated for " + from.toLocalDate() + " -> " + to.toLocalDate());

		List<TokenUsage> result = new ArrayList<>();

		for (JsonNode r : data.path("data")) {

			String date = r.path("date__day").asString("");
			if (date.length() < 10)
				continue;

			// "2026-12-21" or "2026-12-21T00:00:00.000Z"
			OffsetDateTime day = LocalDate.parse(date.substring(0, 10)).atStartOfDay().atOffset(ZoneOffset.UTC);

			String keyName = r.path("api_key_id").asString("");

			TokenUsage u = new TokenUsage();
			u.setProviderId(getProviderId());
			u.setProviderKeyName(keyName.isBlank() ? "unknown" : keyName);
			u.setFrom(day);
			u.setTo(day.plusDays(1));
			u.setTotalTokens((int) Math.min(Integer.MAX_VALUE, r.path("tokens_total").asLong(0)));
			u.setTotalSpent(r.path("total_usage").asDouble(0));
			result.add(u);
		}
		return result;
	}
}
