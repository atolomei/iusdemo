package io.demo.search.ui;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import io.demo.search.model.DateRange;
import io.demo.search.model.DocumentView;
import io.demo.search.model.SearchQuery;
import io.demo.search.model.SearchResponse;
import io.demo.search.service.SearchService;
import io.demo.service.ServiceLocator;

/**
 * UI state of one search session (page scoped). Holds the current
 * {@link SearchQuery} and lazily executes it through the {@link SearchService}
 * (DM layer). Any change to the query invalidates the last response, and every
 * filter change resets the pagination to the first page.
 * <p>
 * Pages are fetched on demand, the full result set is never loaded.
 * </p>
 */
public class SearchContext implements Serializable {

	private static final long serialVersionUID = 1L;

	private SearchQuery query = new SearchQuery();
	private SearchResponse response;
	private String selectedId;
	private DocumentView selected;

	private static SearchService service() {
		return (SearchService) ServiceLocator.getInstance().getBean(SearchService.class);
	}

	public SearchService getService() {
		return service();
	}

	public SearchQuery getQuery() {
		return query;
	}

	/** Executes the query if needed and returns the current page. */
	public SearchResponse getResponse() {
		if (response == null)
			response = service().search(query);
		return response;
	}

	public void invalidate() {
		response = null;
	}

	// --- initial query ---------------------------------------------------

	public void newSearch(String text) {
		SearchQuery q = new SearchQuery();
		q.setText(text);
		q.setSort(query.getSort());
		q.setPageSize(query.getPageSize());
		this.query = q;
		clearSelection();
		invalidate();
	}

	// --- filters (multi value) ------------------------------------------

	public boolean isSelected(String facet, String value) {
		return query.getValues(facet).contains(value);
	}

	public void toggleValue(String facet, String value) {
		List<String> l = query.getFilters().computeIfAbsent(facet, k -> new ArrayList<>());
		if (!l.remove(value))
			l.add(value);
		if (l.isEmpty())
			query.getFilters().remove(facet);
		if (!l.isEmpty())
			query.getDateRanges().remove(facet); // years and From-To are exclusive
		filtersChanged();
	}

	public void removeValue(String facet, String value) {
		List<String> l = query.getFilters().get(facet);
		if (l != null) {
			l.remove(value);
			if (l.isEmpty())
				query.getFilters().remove(facet);
		}
		filtersChanged();
	}

	public void setDateRange(String facet, LocalDate from, LocalDate to) {
		if (from == null && to == null) {
			query.getDateRanges().remove(facet);
		} else {
			query.getDateRanges().put(facet, new DateRange(from, to));
			query.getFilters().remove(facet);
		}
		filtersChanged();
	}

	public void clearFacet(String facet) {
		query.getFilters().remove(facet);
		query.getDateRanges().remove(facet);
		filtersChanged();
	}

	public void clearFilters() {
		query.getFilters().clear();
		query.getDateRanges().clear();
		filtersChanged();
	}

	private void filtersChanged() {
		query.setPage(0);
		clearSelection();
		invalidate();
	}

	// --- sort and pagination ----------------------------------------------

	public void setSort(String sort) {
		query.setSort(sort);
		query.setPage(0);
		invalidate();
	}

	public void goToPage(int page) {
		int max = Math.max(0, getResponse().getTotalPages() - 1);
		query.setPage(Math.max(0, Math.min(page, max)));
		invalidate();
	}

	// --- document detail ------------------------------------------------

	public void select(String id) {
		this.selectedId = id;
		this.selected = null;
	}

	public void clearSelection() {
		this.selectedId = null;
		this.selected = null;
	}

	public String getSelectedId() {
		return selectedId;
	}

	public DocumentView getSelectedDocument() {
		if (selected == null && selectedId != null)
			selected = service().getDocument(selectedId);
		return selected;
	}
}
