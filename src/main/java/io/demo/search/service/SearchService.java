package io.demo.search.service;

import java.util.List;

import io.demo.search.model.DocumentView;
import io.demo.search.model.SearchQuery;
import io.demo.search.model.SearchResponse;
import io.demo.search.model.FacetValue;
import io.demo.search.model.SortOption;

/**
 * DM layer contract for search. UI classes use only this interface and the
 * neutral model in {@code io.demo.search.model}; they never touch the kbee SDK.
 */
public interface SearchService {

	/** Executes the query and returns the requested page plus facets. */
	SearchResponse search(SearchQuery query);

	/** Returns the detail of a document, or null if not found. */
	DocumentView getDocument(String id);

	/**
	 * Searches the values of a (large) list or thesaurus facet.
	 * 
	 * @param facet facet name
	 * @param text  text typed by the user (may be empty)
	 * @param max   max number of values to return
	 */
	List<FacetValue> searchFacetValues(String facet, String text, int max);

	List<SortOption> getSortOptions();
}
