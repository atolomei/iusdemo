package io.demo.search.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Data;

/**
 * Neutral description of a search. Independent of the kbee server model.
 * <ul>
 * <li>{@code filters}: selected values per facet name (multi value)</li>
 * <li>{@code dateRanges}: From-To (day precision) per date facet name</li>
 * </ul>
 */
@Data
public class SearchQuery implements Serializable {

	private static final long serialVersionUID = 1L;

	public static final int DEFAULT_PAGE_SIZE = 25;

	private String text;
	private Map<String, List<String>> filters = new LinkedHashMap<>();
	private Map<String, DateRange> dateRanges = new LinkedHashMap<>();
	private String sort;
	private int page = 0;
	private int pageSize = DEFAULT_PAGE_SIZE;

	public List<String> getValues(String facet) {
		List<String> l = filters.get(facet);
		return l != null ? l : new ArrayList<>();
	}

	public boolean hasFilters() {
		return !filters.isEmpty() || !dateRanges.isEmpty();
	}

	public SearchQuery copy() {
		SearchQuery q = new SearchQuery();
		q.text = text;
		filters.forEach((k, v) -> q.filters.put(k, new ArrayList<>(v)));
		dateRanges.forEach((k, v) -> q.dateRanges.put(k, new DateRange(v.getFrom(), v.getTo())));
		q.sort = sort;
		q.page = page;
		q.pageSize = pageSize;
		return q;
	}
}
