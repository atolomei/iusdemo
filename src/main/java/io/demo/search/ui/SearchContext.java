package io.demo.search.ui;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.model.catalog.TipoDocumento;
import io.demo.search.lexical.LexicalSearchMapper;
import io.demo.search.lexical.LexicalSearchResponse;
import io.demo.search.model.DateRange;
import io.demo.search.model.DocumentView;
import io.demo.search.model.Facet;
import io.demo.search.model.FacetType;
import io.demo.search.model.FacetValue;
import io.demo.search.model.SearchQuery;
import io.demo.search.model.SearchResponse;
import io.demo.search.service.SearchService;
import io.demo.service.JudicialCatalogService;
import io.demo.service.KbeeService;
import io.demo.service.ServiceLocator;
import kbee.api.model.ApiFacetOptions;
import kbee.api.model.ApiSearch;
import kbee.api.model.ApiSearchOptions;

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

	/** values returned by the server for each facet */
	public static final int FACET_LIMIT = 10;
	/** years returned for the date facet */
	public static final int YEARS_LIMIT = 12;

	/** attributes (aliases) included in each result */
	private static final List<String> ATTRIBUTES = List.of("juez", "caratula", "tipo", "tribunal", "fecha");

	/** text filter of the values of each facet (by facet name) */
	private final Map<String, String> facetFilters = new LinkedHashMap<>();
	/** name of the date facet, updated with the one sent by the server */
	private String dateFacetName = "attr01datemember";
	/** name of the document type facet, updated with the one sent by the server */
	private String tipoFacetName = "clsf05member";
	/** one value key of each facet, used to build the keys of other values */
	private final Map<String, String> sampleKeys = new LinkedHashMap<>();

	private SearchQuery query = new SearchQuery();
	private SearchResponse response;
	private String selectedId;
	private DocumentView selected;

	/** criteria of the lexical search form, null if it is not a lexical search */
	private ApiSearch lexicalSearch;
	/** filters of the search form removed by the user */
	private final Set<String> removedFormFilters = new LinkedHashSet<>();
	/** labels of the facets and values applied as filters */
	private final Map<String, String> labels = new LinkedHashMap<>();
	/** incremented every time the filters change */
	private int filtersRevision = 0;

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
		if (response == null) {
			response = isLexical() ? executeLexical() : service().search(query);
			remember(response);
		}
		return response;
	}

	/** keeps the labels, so applied values can be displayed even if filtered out */
	private void remember(SearchResponse r) {
		for (Facet f : r.getFacets()) {
			labels.put(f.getName(), f.getLabel());
			if (f.getType() == FacetType.DATE_RANGE)
				dateFacetName = f.getName();
			if ("Tipo Documento".equals(f.getLabel()))
				tipoFacetName = f.getName();
			for (FacetValue v : f.getValues()) {
				labels.put(v.getKey(), v.getLabel());
				sampleKeys.put(f.getName(), v.getKey());
			}
		}
	}

	// --- facet values filter ---------------------------------------------

	/** facet of the current response, an empty one if the server did not send it */
	public Facet getFacet(String name) {
		for (Facet f : getResponse().getFacets())
			if (f.getName().equals(name))
				return f;
		Facet f = new Facet();
		f.setName(name);
		f.setLabel(getLabel(name));
		return f;
	}

	public String getFacetFilter(String facet) {
		return facetFilters.get(facet);
	}

	/**
	 * Filters the values of a facet (the documents of the result are not
	 * affected) and runs the search.
	 * 
	 * @param text null or blank to remove the filter
	 * @return false if the search failed, in that case nothing changes
	 */
	public boolean setFacetFilter(String facet, String text) {
		String previous = facetFilters.get(facet);
		SearchResponse previousResponse = response;

		if (text == null || text.isBlank())
			facetFilters.remove(facet);
		else
			facetFilters.put(facet, text.trim());
		invalidate();
		getResponse();

		if (!isLexicalError())
			return true;

		if (previous == null)
			facetFilters.remove(facet);
		else
			facetFilters.put(facet, previous);
		response = previousResponse;
		return false;
	}

	public void invalidate() {
		response = null;
	}

	// --- lexical search (KBEE server) ------------------------------------

	public void newLexicalSearch(ApiSearch search) {
		this.lexicalSearch = search;
		this.removedFormFilters.clear();
		this.facetFilters.clear();
		this.query = new SearchQuery();
		clearSelection();
		invalidate();
	}

	public boolean isLexical() {
		return lexicalSearch != null;
	}

	public LexicalSearchResponse getLexicalResponse() {
		return (LexicalSearchResponse) getResponse();
	}

	/** true if the last lexical search failed (does not execute the search) */
	public boolean isLexicalError() {
		return response instanceof LexicalSearchResponse r && r.isError();
	}

	/** sets the page to retrieve; the last response is kept if nothing changed */
	public void prepareLexical(int page, int pageSize, String sort) {
		if (query.getPage() == page && query.getPageSize() == pageSize && Objects.equals(query.getSort(), sort))
			return;
		query.setPage(page);
		query.setPageSize(pageSize);
		query.setSort(sort);
		invalidate();
	}

	private LexicalSearchResponse executeLexical() {
		KbeeService kbee = (KbeeService) ServiceLocator.getInstance().getBean(KbeeService.class);
		return LexicalSearchMapper.toResponse(kbee.lexicalSearch(buildApiSearch()), query.getPage(), query.getPageSize(), facetFilters.keySet());
	}

	/** criteria of the form plus the selected facets, page and sort */
	private ApiSearch buildApiSearch() {

		Map<String, Object> filters = new LinkedHashMap<>();
		filters.putAll(getFormFilters());

		List<String> facets = new ArrayList<>();
		// the server combines the elements with AND, and the terms of one element
		// (separated by |) with OR: one element per facet
		query.getFilters().values().forEach(values -> facets.add(String.join("|", values)));
		// the server filters a date range as a facet member: "facet/[from TO to]"
		for (Map.Entry<String, DateRange> e : query.getDateRanges().entrySet()) {
			DateRange r = e.getValue();
			String from = r.getFrom() != null ? r.getFrom() + "T00:00:00Z" : "*";
			String to = r.getTo() != null ? r.getTo() + "T23:59:59Z" : "*";
			facets.add(e.getKey() + "/[" + from + " TO " + to + "]");
			filters.remove("fecha"); // replaces the period of the form
		}
		// the document type of the form is sent as a facet: "facet/id|facet/id"
		if (filters.remove(TipoDocumento.ClassifierAlias) instanceof Collection<?> ids && !ids.isEmpty())
			facets.add(ids.stream().map(id -> tipoFacetName + "/" + id).collect(Collectors.joining("|")));
		if (!facets.isEmpty())
			filters.put("facets", facets);

		ApiSearch s = new ApiSearch();
		s.setSite(lexicalSearch.getSite());
		s.setOptions(buildOptions());
		s.setAttributes(ATTRIBUTES);
		s.setFacets(true);
		s.setFilters(filters);
		s.setPage(query.getPage());
		s.setPageSize(query.getPageSize());
		s.setSort(query.getSort());
		return s;
	}

	/** the server requires facetLimit, and a limit on every entry of facetOptions */
	private ApiSearchOptions buildOptions() {
		Map<String, ApiFacetOptions> facetOptions = new LinkedHashMap<>();

		ApiFacetOptions years = new ApiFacetOptions();
		years.setLimit(YEARS_LIMIT);
		facetOptions.put(dateFacetName, years);

		for (Map.Entry<String, String> e : facetFilters.entrySet()) {
			ApiFacetOptions o = new ApiFacetOptions();
			o.setFilter(e.getValue());
			o.setLimit(FACET_LIMIT);
			facetOptions.put(e.getKey(), o);
		}

		ApiSearchOptions options = new ApiSearchOptions();
		options.setFacetLimit(FACET_LIMIT);
		options.setFacetOptions(facetOptions);
		return options;
	}

	/** true if any filter is applied, from the search form (text included) or the facets */
	public boolean hasAppliedFilters() {
		if (query.hasFilters())
			return true;
		// the restriction to all the document types is not a filter of the user
		return getFormFilters().entrySet().stream().anyMatch(e -> !e.getKey().equals(TipoDocumento.ClassifierAlias) || isSingle(e.getValue()));
	}

	private static boolean isSingle(Object ids) {
		return ids instanceof Collection<?> c && c.size() == 1;
	}

	/**
	 * Filters of the search form still applied (text, fecha, juez, voz,
	 * tipodocumento). If no document type is applied, a lexical search is
	 * restricted to all the offered ones.
	 */
	public Map<String, Object> getFormFilters() {
		Map<String, Object> filters = new LinkedHashMap<>();
		if (lexicalSearch != null && lexicalSearch.getFilters() != null)
			filters.putAll(lexicalSearch.getFilters());
		filters.keySet().removeAll(removedFormFilters);
		if (lexicalSearch != null && !filters.containsKey(TipoDocumento.ClassifierAlias)) {
			JudicialCatalogService catalog = (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
			List<String> tipos = catalog.getTipoDocumentoIds();
			if (!tipos.isEmpty())
				filters.put(TipoDocumento.ClassifierAlias, tipos);
		}
		return filters;
	}

	public void removeFormFilter(String key) {
		removedFormFilters.add(key);
		filtersChanged();
	}

	/** searches the values of a facet */
	public List<FacetValue> searchFacetValues(String facet, String text, int max) {
		if (!isLexical())
			return service().searchFacetValues(facet, text, max);
		String t = text.toLowerCase(Locale.ROOT);
		List<FacetValue> list = new ArrayList<>();
		for (Facet f : getResponse().getFacets())
			if (f.getName().equals(facet))
				for (FacetValue v : f.getValues())
					if (list.size() < max && v.getLabel().toLowerCase(Locale.ROOT).contains(t))
						list.add(v);
		return list;
	}

	/** label of an applied facet or value, the key itself if unknown */
	public String getLabel(String key) {
		return labels.getOrDefault(key, key);
	}

	public int getFiltersRevision() {
		return filtersRevision;
	}

	// --- initial query ---------------------------------------------------

	public void newSearch(String text) {
		this.lexicalSearch = null;
		this.facetFilters.clear();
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

	/**
	 * Values applied to a facet. A juez / materia received from the search form
	 * counts as applied to its facet.
	 */
	public List<String> getSelected(Facet facet) {
		List<String> selected = new ArrayList<>(query.getValues(facet.getName()));
		String key = formKey(facet);
		if (key != null && getFormFilters().get(key) instanceof Collection<?> ids
				// all the document types: no value is marked as selected
				&& (!key.equals(TipoDocumento.ClassifierAlias) || ids.size() == 1))
			for (Object id : ids) {
				String value = toValueKey(facet, String.valueOf(id));
				if (!selected.contains(value))
					selected.add(value);
			}
		return selected;
	}

	/**
	 * Replaces the selection of a facet. All the values form one OR block (facets
	 * are combined with AND), so the form filter of the same facet is absorbed.
	 */
	public void applySelection(Facet facet, Collection<String> values) {
		String name = facet.getName();

		if (values.isEmpty())
			query.getFilters().remove(name);
		else {
			query.getFilters().put(name, new ArrayList<>(values));
			query.getDateRanges().remove(name); // years and From-To are exclusive
			if (facet.getType() == FacetType.DATE_RANGE)
				removedFormFilters.add("fecha"); // overrides the period of the form
		}
		if (formKey(facet) != null)
			removedFormFilters.add(formKey(facet));
		filtersChanged();
	}

	/**
	 * More values of a facet from the server. Pending: the KBEE endpoint is not
	 * available yet, so nothing is returned.
	 */
	public List<FacetValue> loadFacetValues(String facet, int offset, int limit) {
		return new ArrayList<>();
	}

	/** key of the search form filter related to the facet, null if none */
	private static String formKey(Facet facet) {
		if ("Juez".equals(facet.getLabel()))
			return Juez.ClassifierAlias;
		if ("Voz".equals(facet.getLabel()))
			return Materia.ClassifierAlias;
		if ("Tipo Documento".equals(facet.getLabel()))
			return TipoDocumento.ClassifierAlias;
		return null;
	}

	/**
	 * Facet value key of a search form id: the keys may be prefixed with the
	 * facet ("facet/id").
	 */
	private String toValueKey(Facet facet, String id) {
		for (FacetValue v : facet.getValues()) {
			// a key may end with "*"
			String key = v.getKey().replaceAll("\\*$", "");
			if (key.equals(id) || key.endsWith("/" + id))
				return v.getKey();
		}
		// the values may be filtered out: use a previously received key
		String sample = sampleKeys.get(facet.getName());
		if (sample != null) {
			int i = sample.lastIndexOf('/');
			if (i >= 0)
				return sample.substring(0, i + 1) + id;
		}
		return id;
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
			removedFormFilters.add("fecha");
			query.getFilters().remove(facet);
		}
		filtersChanged();
	}

	public void clearFacet(String facet) {
		query.getFilters().remove(facet);
		query.getDateRanges().remove(facet);
		filtersChanged();
	}

	/** removes every filter, including the ones of the search form */
	public void clearFilters() {
		removedFormFilters.addAll(getFormFilters().keySet());
		query.getFilters().clear();
		query.getDateRanges().clear();
		filtersChanged();
	}

	private void filtersChanged() {
		filtersRevision++;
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
