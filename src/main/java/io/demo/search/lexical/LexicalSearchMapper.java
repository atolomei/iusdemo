package io.demo.search.lexical;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import io.demo.search.model.Facet;
import io.demo.search.model.FacetType;
import io.demo.search.model.FacetValue;
import kbee.api.model.ApiAttributeValues;
import kbee.api.model.ApiFacet;
import kbee.api.model.ApiValue;
import kbee.api.model.ApiFile;
import kbee.api.model.ApiMember;
import kbee.api.model.ApiProxy;
import kbee.api.model.ApiResponse;
import kbee.api.model.ApiSearchResult;

/** Maps the response of the KBEE server into the light model used by the UI. */
public final class LexicalSearchMapper {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private static final String FECHA = "Fecha";

	/** facets displayed (display name), in this order */
	private static final List<String> FACETS = List.of("Tribunal", "Juez", "Voz", FECHA, "Tipo Documento", "Disidencia");

	/** keys of the metainfo that may contain the fragments */
	private static final List<String> SNIPPET_KEYS = List.of("snippets", "snippet", "highlights", "highlight", "highlighting");

	private LexicalSearchMapper() {
	}

	/**
	 * @param source         response of the server, null if the search failed
	 * @param filteredFacets facets with a text filter, kept even without values
	 */
	public static LexicalSearchResponse toResponse(ApiResponse<ApiSearchResult> source, int page, int pageSize, Set<String> filteredFacets) {

		LexicalSearchResponse r = new LexicalSearchResponse();
		r.setPage(page);
		r.setPageSize(pageSize);

		if (source == null) {
			r.setError(true);
			return r;
		}

		r.setTotal(source.getSize());
		if (source.getPage() != null)
			for (ApiSearchResult result : source.getPage())
				if (result != null && result.getFile() != null)
					r.getDocuments().add(toDocumento(result));
		r.setFacets(toFacets(source.getFacets(), filteredFacets));
		return r;
	}

	static LexicalDocumento toDocumento(ApiSearchResult result) {

		ApiFile file = result.getFile();

		LexicalDocumento d = new LexicalDocumento();
		d.setId(file.getId() != null ? file.getId() : String.valueOf(file.getExternalId()));
		String caratula = String.join(" ", values(file, "caratula"));
		d.setTitle(!caratula.isBlank() ? caratula : file.getDisplayName() != null ? file.getDisplayName() : d.getId());
		d.setSubtitle(subtitle(file));
		d.setPjsfDocumentId(sentenciaId(file));
		d.setResumen(file.getAttributeValue("Resumen"));
		d.setQueryLevel(-1); // the query level only applies to semantic searches
		if (result.getScore() != null)
			d.setScore(result.getScore().doubleValue());

		if (file.getRelationships() != null)
			for (ApiProxy p : file.getRelationships())
				if ("sumario".equalsIgnoreCase(p.getRel()) && p.getHRef() != null)
					d.getSumarioHrefs().add(p.getHRef());

		d.setSnippets(snippets(result.getMetainfo()));
		return d;
	}

	/** "Fecha - Tribunal", e.g. "31/08/2026 - Corte Suprema de Justicia" */
	private static String subtitle(ApiFile file) {
		List<String> parts = new ArrayList<>();
		values(file, "fecha").stream().findFirst().ifPresent(f -> parts.add(formatDate(f)));
		String tribunal = String.join(", ", values(file, "tribunal"));
		if (!tribunal.isEmpty())
			parts.add(tribunal);
		return String.join(" - ", parts);
	}

	/** all the values of an attribute or classifier of the file */
	private static List<String> values(ApiFile file, String alias) {
		List<String> list = new ArrayList<>();
		if (file.getAttributes() != null)
			for (ApiAttributeValues a : file.getAttributes())
				if (a.getAttribute() != null && alias.equals(normalize(a.getAttribute().getName())))
					for (ApiValue v : a.getValues())
						if (v.getValue() != null && !v.getValue().isBlank())
							list.add(v.getValue().trim());
		return list;
	}

	/** "Tipo Documento" -> "tipodocumento", "Carátula" -> "caratula" */
	private static String normalize(String name) {
		if (name == null)
			return "";
		return Normalizer.normalize(name, Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
	}

	private static String formatDate(String s) {
		try {
			return LocalDate.parse(s.substring(0, 10)).format(DATE);
		} catch (RuntimeException e) {
			return s;
		}
	}

	/** id of the sentencia; for a sumario ("52783-5") the one it belongs to */
	private static String sentenciaId(ApiFile file) {
		String id = file.getExternalId();
		if ((id == null || id.isBlank()) && file.getRelationships() != null)
			for (ApiProxy p : file.getRelationships())
				if ("fallo".equalsIgnoreCase(p.getRel()) && p.getHRef() != null) {
					id = p.getHRef().substring(p.getHRef().lastIndexOf('/') + 1);
					break;
				}
		if (id == null || id.isBlank())
			return null;
		int i = id.indexOf('-');
		return i > 0 ? id.substring(0, i) : id;
	}

	/* ---------------------------------------------------------- facets */

	static List<Facet> toFacets(List<ApiFacet> source, Set<String> filteredFacets) {
		List<Facet> list = new ArrayList<>();
		if (source == null)
			return list;
		for (String label : FACETS)
			for (ApiFacet a : source)
				if (label.equalsIgnoreCase(a.getDisplayName()) && (filteredFacets.contains(a.getName()) || (a.getValues() != null && !a.getValues().isEmpty())))
					list.add(toFacet(a, label));
		return list;
	}

	private static Facet toFacet(ApiFacet a, String label) {
		Facet f = new Facet();
		f.setName(a.getName());
		f.setLabel(label);
		f.setType(FECHA.equals(label) ? FacetType.DATE_RANGE : FacetType.LIST);
		for (ApiMember m : a.getValues() != null ? a.getValues() : List.<ApiMember>of())
			f.getValues().add(new FacetValue(m.getId(), m.getDisplayName() != null ? m.getDisplayName() : m.getId(), m.getCount()));
		return f;
	}

	/* -------------------------------------------------------- snippets */

	static List<String> snippets(Map<String, Object> metainfo) {
		List<String> list = new ArrayList<>();
		if (metainfo != null)
			for (Map.Entry<String, Object> e : metainfo.entrySet())
				if (e.getKey() != null && SNIPPET_KEYS.contains(e.getKey().toLowerCase()))
					collect(e.getValue(), list);
		return list;
	}

	/** the value may be a text, a list, or a map (field -> list) */
	private static void collect(Object value, List<String> out) {
		if (value instanceof Map<?, ?> m)
			m.values().forEach(v -> collect(v, out));
		else if (value instanceof Collection<?> c)
			c.forEach(v -> collect(v, out));
		else if (value instanceof String s) {
			String t = clean(s);
			if (!t.isBlank())
				out.add(t);
		}
	}

	/**
	 * A fragment may start or end in the middle of a tag: only the highlight marks
	 * are kept.
	 */
	static String clean(String s) {
		String t = s.replaceAll("(?i)<(em|b|strong|mark)(\\s[^>]*)?>", "\u0001").replaceAll("(?i)</(em|b|strong|mark)>", "\u0002");
		t = t.replaceAll("<[^>]*>", " ").replaceAll("^[^<>]*>", "").replaceAll("<[^>]*$", "");
		t = t.replace("<", "&lt;").replace(">", "&gt;");
		return t.replace("\u0001", "<mark>").replace("\u0002", "</mark>").trim();
	}
}
