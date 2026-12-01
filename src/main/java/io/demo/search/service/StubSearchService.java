package io.demo.search.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import io.demo.search.model.DateRange;
import io.demo.search.model.DocumentView;
import io.demo.search.model.Facet;
import io.demo.search.model.FacetType;
import io.demo.search.model.FacetValue;
import io.demo.search.model.SearchHit;
import io.demo.search.model.SearchQuery;
import io.demo.search.model.SearchResponse;
import io.demo.search.model.SortOption;

/**
 * In-memory implementation used until the kbee server endpoint
 * ({@code KbeeApiService.search(ApiSearch)}) is available to the demo. It lets
 * the UI be built and tested end to end. Replace it by registering a
 * {@code KbeeSearchService} bean annotated {@code @Primary}.
 */
@Service
public class StubSearchService implements SearchService {

	public static final String F_COURT = "court";
	public static final String F_SUBJECT = "subject";
	public static final String F_DATE = "date";
	public static final String F_TESAURO = "tesauro";

	private static final String[] COURTS = { "Corte Suprema", "Camara Civil", "Camara Penal", "Juzgado Laboral", "Tribunal Fiscal" };
	private static final String[] SUBJECTS = { "Contratos", "Daños", "Laboral", "Penal", "Familia", "Sucesiones", "Consumidor" };
	private static final String[] TERMS = { "Responsabilidad", "Prescripcion", "Costas", "Medida cautelar", "Competencia", "Prueba" };

	private final List<DocumentView> docs = new ArrayList<>();
	private final Map<String, String[]> docFacets = new LinkedHashMap<>();

	public StubSearchService() {
		for (int i = 1; i <= 240; i++) {
			DocumentView d = new DocumentView();
			d.setId("doc-" + i);
			String court = COURTS[i % COURTS.length];
			String subject = SUBJECTS[(i * 3) % SUBJECTS.length];
			String term = TERMS[(i * 7) % TERMS.length];
			d.setTitle("Sentencia " + i + " - " + subject);
			d.setDate(LocalDate.of(2015 + (i % 11), 1 + (i % 12), 1 + (i % 28)));
			d.setBody("Texto del fallo " + i + ". Materia: " + subject + ". Tribunal: " + court + ". Concepto: " + term + ".");
			d.getProperties().put("Tribunal", court);
			d.getProperties().put("Materia", subject);
			docs.add(d);
			docFacets.put(d.getId(), new String[] { court, subject, term });
		}
	}

	@Override
	public SearchResponse search(SearchQuery q) {

		List<DocumentView> matches = docs.stream().filter(d -> matches(d, q, null)).collect(Collectors.toList());

		sort(matches, q.getSort());

		SearchResponse r = new SearchResponse();
		r.setTotal(matches.size());
		r.setPage(q.getPage());
		r.setPageSize(q.getPageSize());

		int from = Math.min(q.getPage() * q.getPageSize(), matches.size());
		int to = Math.min(from + q.getPageSize(), matches.size());
		for (DocumentView d : matches.subList(from, to))
			r.getHits().add(toHit(d));

		r.getFacets().add(listFacet(F_COURT, "Tribunal", FacetType.LIST, 0, q));
		r.getFacets().add(listFacet(F_SUBJECT, "Materia", FacetType.LIST, 1, q));
		r.getFacets().add(dateFacet(q));
		r.getFacets().add(listFacet(F_TESAURO, "Tesauro", FacetType.THESAURUS, 2, q));
		return r;
	}

	@Override
	public DocumentView getDocument(String id) {
		return docs.stream().filter(d -> d.getId().equals(id)).findFirst().orElse(null);
	}

	@Override
	public List<FacetValue> searchFacetValues(String facet, String text, int max) {
		String t = text == null ? "" : text.toLowerCase(Locale.ROOT);
		String[] source = F_COURT.equals(facet) ? COURTS : F_SUBJECT.equals(facet) ? SUBJECTS : TERMS;
		List<FacetValue> list = new ArrayList<>();
		for (String s : source) {
			if (s.toLowerCase(Locale.ROOT).contains(t))
				list.add(new FacetValue(s, s, 0));
			if (list.size() >= max)
				break;
		}
		return list;
	}

	@Override
	public List<SortOption> getSortOptions() {
		List<SortOption> l = new ArrayList<>();
		l.add(new SortOption("relevance", "Relevancia"));
		l.add(new SortOption("date_desc", "Fecha (mas reciente)"));
		l.add(new SortOption("date_asc", "Fecha (mas antigua)"));
		l.add(new SortOption("title", "Titulo"));
		return l;
	}

	// ----------------------------------------------------------------------

	/** @param ignoreFacet facet excluded from the match (for facet counts) */
	private boolean matches(DocumentView d, SearchQuery q, String ignoreFacet) {

		if (q.getText() != null && !q.getText().isBlank()) {
			String t = q.getText().toLowerCase(Locale.ROOT);
			if (!d.getTitle().toLowerCase(Locale.ROOT).contains(t) && !d.getBody().toLowerCase(Locale.ROOT).contains(t))
				return false;
		}

		String[] f = docFacets.get(d.getId());
		String[] names = { F_COURT, F_SUBJECT, F_TESAURO };

		for (int i = 0; i < names.length; i++) {
			if (names[i].equals(ignoreFacet))
				continue;
			List<String> sel = q.getFilters().get(names[i]);
			if (sel != null && !sel.isEmpty() && !sel.contains(f[i]))
				return false;
		}

		if (!F_DATE.equals(ignoreFacet)) {
			List<String> years = q.getFilters().get(F_DATE);
			if (years != null && !years.isEmpty() && !years.contains(String.valueOf(d.getDate().getYear())))
				return false;
			DateRange range = q.getDateRanges().get(F_DATE);
			if (range != null && !range.isEmpty() && !range.contains(d.getDate()))
				return false;
		}
		return true;
	}

	private Facet listFacet(String name, String label, FacetType type, int idx, SearchQuery q) {
		Map<String, Long> counts = new TreeMap<>();
		docs.stream().filter(d -> matches(d, q, name)).forEach(d -> counts.merge(docFacets.get(d.getId())[idx], 1L, Long::sum));
		Facet f = new Facet();
		f.setName(name);
		f.setLabel(label);
		f.setType(type);
		counts.forEach((k, v) -> f.getValues().add(new FacetValue(k, k, v)));
		return f;
	}

	private Facet dateFacet(SearchQuery q) {
		Map<Integer, Long> counts = new TreeMap<>(Comparator.reverseOrder());
		docs.stream().filter(d -> matches(d, q, F_DATE)).forEach(d -> counts.merge(d.getDate().getYear(), 1L, Long::sum));
		Facet f = new Facet();
		f.setName(F_DATE);
		f.setLabel("Fecha");
		f.setType(FacetType.DATE_RANGE);
		counts.forEach((k, v) -> f.getValues().add(new FacetValue(String.valueOf(k), String.valueOf(k), v)));
		return f;
	}

	private void sort(List<DocumentView> l, String sort) {
		if ("date_desc".equals(sort))
			l.sort(Comparator.comparing(DocumentView::getDate).reversed());
		else if ("date_asc".equals(sort))
			l.sort(Comparator.comparing(DocumentView::getDate));
		else if ("title".equals(sort))
			l.sort(Comparator.comparing(DocumentView::getTitle));
	}

	private SearchHit toHit(DocumentView d) {
		SearchHit h = new SearchHit();
		h.setId(d.getId());
		h.setTitle(d.getTitle());
		h.setSummary(d.getBody());
		h.setType(d.getProperties().get("Tribunal"));
		h.setDate(d.getDate());
		return h;
	}
}
