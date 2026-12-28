package io.demo.service.rag;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import io.demo.model.RAGSentencia;

/**
 * Result of a query: the list of {@link RAGSentencia} plus the data of the
 * {@link RagResponse} the UI needs.
 */
public class QueryResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private final String queryId;
	private final String parentId;
	private final List<RAGSentencia> results;
	private final Boolean exploreMoreResults;

	public QueryResponse(String queryId, String parentId, List<RAGSentencia> results, Boolean exploreMoreResults) {
		this.queryId = queryId;
		this.parentId = parentId;
		this.results = results != null ? results : new ArrayList<>();
		this.exploreMoreResults = exploreMoreResults;
	}

	public String getQueryId() {
		return queryId;
	}

	public String getParentId() {
		return parentId;
	}

	public List<RAGSentencia> getResults() {
		return results;
	}

	public Boolean getExploreMoreResults() {
		return exploreMoreResults;
	}

	public boolean isExploreMoreResults() {
		return Boolean.TRUE.equals(exploreMoreResults);
	}
}
