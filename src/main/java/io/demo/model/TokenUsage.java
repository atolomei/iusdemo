package io.demo.model;

import java.io.Serializable;
import java.time.OffsetDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;

/**
 * Tokens used and money spent on an LLM provider API key during a period
 * (normally one UTC day). See {@code db/tokenusage.sql}.
 */
@Entity
@Table(name = "tokenusage")
public class TokenUsage implements Serializable {

	private static final long serialVersionUID = 1L;

	public static final String PROVIDER_OPENAI = "openai";
	public static final String PROVIDER_OPENROUTER = "openrouter";

	@Id
	@Column(name = "id")
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequence_tokenusage_id")
	@SequenceGenerator(name = "sequence_tokenusage_id", sequenceName = "sequence_tokenusage_id", allocationSize = 1)
	private Long id;

	/** start of the period (inclusive) */
	@Column(name = "period_from", nullable = false)
	private OffsetDateTime from;

	/** end of the period (exclusive) */
	@Column(name = "period_to", nullable = false)
	private OffsetDateTime to;

	@Column(name = "provider_id", length = 256, nullable = false)
	private String providerId;

	@Column(name = "provider_key_name", length = 256, nullable = false)
	private String providerKeyName;

	@Column(name = "total_tokens")
	private Integer totalTokens;

	/** USD */
	@Column(name = "total_spent")
	private Double totalSpent;

	public TokenUsage() {
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public OffsetDateTime getFrom() {
		return from;
	}

	public void setFrom(OffsetDateTime from) {
		this.from = from;
	}

	public OffsetDateTime getTo() {
		return to;
	}

	public void setTo(OffsetDateTime to) {
		this.to = to;
	}

	public String getProviderId() {
		return providerId;
	}

	public void setProviderId(String providerId) {
		this.providerId = providerId;
	}

	public String getProviderKeyName() {
		return providerKeyName;
	}

	public void setProviderKeyName(String providerKeyName) {
		this.providerKeyName = providerKeyName;
	}

	public Integer getTotalTokens() {
		return totalTokens;
	}

	public void setTotalTokens(Integer totalTokens) {
		this.totalTokens = totalTokens;
	}

	public Double getTotalSpent() {
		return totalSpent;
	}

	public void setTotalSpent(Double totalSpent) {
		this.totalSpent = totalSpent;
	}

	@Override
	public String toString() {
		return "TokenUsage { " + providerId + "/" + providerKeyName + " " + from + " -> " + to + " tokens=" + totalTokens + " spent=" + totalSpent + " }";
	}
}
