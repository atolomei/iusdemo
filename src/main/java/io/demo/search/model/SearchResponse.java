package io.demo.search.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;

/** One page of results plus the facets of the whole result set. */
@Data
public class SearchResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private List<SearchHit> hits = new ArrayList<>();
	private List<Facet> facets = new ArrayList<>();
	private long total;
	private int page;
	private int pageSize = SearchQuery.DEFAULT_PAGE_SIZE;

	public int getTotalPages() {
		return pageSize <= 0 ? 0 : (int) ((total + pageSize - 1) / pageSize);
	}

	public boolean hasPrevious() {
		return page > 0;
	}

	public boolean hasNext() {
		return page + 1 < getTotalPages();
	}
}
