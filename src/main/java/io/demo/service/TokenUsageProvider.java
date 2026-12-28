package io.demo.service;

import java.time.OffsetDateTime;
import java.util.List;

import io.demo.model.TokenUsage;

/**
 * Source of token usage data. Today the vendors are queried directly
 * ({@link OpenAITokenUsageProvider}, {@link OpenRouterTokenUsageProvider}); a
 * provider backed by the KBEE-RAG API can replace them later without changes to
 * the table or the report.
 */
public interface TokenUsageProvider {

	/** value stored in {@code tokenusage.provider_id} */
	String getProviderId();

	/** false when there are no credentials configured */
	boolean isEnabled();

	/**
	 * Usage of every key, one row per key per UTC day in [from, to) (days without
	 * usage may be omitted).
	 * 
	 * @param from start of a UTC day
	 * @param to   start of a UTC day, after from
	 */
	List<TokenUsage> collect(OffsetDateTime from, OffsetDateTime to) throws Exception;
}
