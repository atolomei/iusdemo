package io.demo.judicial;

import java.text.Normalizer;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import io.demo.Logger;
import io.demo.service.Settings;

/**
 * Maps the generic KBEE content structure (JSON of an {@code ApiFile}:
 * attributes + classifiers) into the simplified judicial object model.
 */
@Component
public class KbeeJudicialMapper {

	static private Logger logger = Logger.getLogger(KbeeJudicialMapper.class.getName());

	/** attributes copied as is into {@link Sentencia#getMetadatos()} */
	private static final Set<String> METADATA = Set.of("cita", "resolucion", "numero cuij", "numero saij", "tomo ano", "pagina inicio", "pagina fin", "id");

	private final ObjectMapper om = new ObjectMapper();
	private final Settings settings;

	public KbeeJudicialMapper(Settings settings) {
		this.settings = settings;
	}

	public JsonNode read(String json) {
		try {
			return om.readTree(json);
		} catch (Exception e) {
			throw new IllegalArgumentException("Invalid KBEE json", e);
		}
	}

	/* ------------------------------------------------------------ type */

	public boolean isSentencia(JsonNode doc) {
		return "fallo".equals(norm(className(doc)));
	}

	public boolean isSumario(JsonNode doc) {
		return "sumario".equals(norm(className(doc)));
	}

	private String className(JsonNode doc) {
		String c = text(doc.path("className"));
		if (c == null)
			c = text(doc.path("contentClass").path("name"));
		return c;
	}

	/* ------------------------------------------------------- sentencia */

	public Sentencia toSentencia(String json) {
		return toSentencia(read(json));
	}

	public Sentencia toSentencia(JsonNode doc) {

		Sentencia s = new Sentencia();
		s.setKbeeid(text(doc.path("id")));
		s.setPjsfid(text(doc.path("externalId")));

		String caratula = attr(doc, "Carátula");
		s.setCaratula(caratula != null ? caratula : text(doc.path("title")));
		s.setTexto(attr(doc, "Texto"));
		s.setFecha(parseDate(attr(doc, "Fecha")));

		String resumen = attr(doc, "Resumen");
		if (resumen != null)
			s.setResumen(new Resumen(resumen, null));

		for (JsonNode v : classifierValues(doc, "Tribunal")) {
			String name = valueName(v);
			if (name != null) {
				s.setTribunal(new Tribunal(name));
				break;
			}
		}

		for (JsonNode v : classifierValues(doc, "Juez"))
			s.getJueces().add(toJuez(v));

		for (String r : attrAll(doc, "Referencia"))
			s.getReferencias().add(new Referencia(Referencia.Tipo.NORMA, r, null));

		for (String r : attrAll(doc, "Cita Jurisprudencia")) {
			int i = r.indexOf('|');
			s.getReferencias().add(i > 0 ? new Referencia(Referencia.Tipo.JURISPRUDENCIA, r.substring(0, i).trim(), r.substring(i + 1).trim()) : new Referencia(Referencia.Tipo.JURISPRUDENCIA, r, null));
		}

		for (JsonNode a : doc.path("attributes")) {
			String name = text(a.path("attribute").path("name"));
			if (name != null && METADATA.contains(norm(name))) {
				String v = firstValue(a);
				if (v != null)
					s.getMetadatos().put(name, v);
			}
		}

		// sumarios (title only): complete objects are loaded by the service
		for (JsonNode r : doc.path("relationships")) {
			if ("sumario".equals(norm(text(r.path("rel"))))) {
				Sumario su = new Sumario();
				su.setKbeeid(lastSegment(text(r.path("href"))));
				su.setPjsfid(s.getPjsfid());
				su.setTitle(text(r.path("name")));
				s.getSumarios().add(su);
			}
		}
		return s;
	}

	/** splits "text|context"; context is null when missing or blank */
	private Referencia toReferencia(Referencia.Tipo tipo, String value) {
		int i = value.indexOf('|');
		if (i < 0)
			return new Referencia(tipo, value.trim(), null);
		String text = value.substring(0, i).trim();
		String context = value.substring(i + 1).trim();
		return new Referencia(tipo, text, context.isEmpty() ? null : context);
	}

	/** KBEE ids (externalId, e.g. "52783-5") of the sumarios of the sentencia */
	public List<String> sumarioIds(JsonNode sentenciaDoc) {
		List<String> ids = new ArrayList<>();
		for (JsonNode r : sentenciaDoc.path("relationships"))
			if ("sumario".equals(norm(text(r.path("rel"))))) {
				String id = lastSegment(text(r.path("href")));
				if (id != null)
					ids.add(id);
			}
		return ids;
	}

	/** sumario id (last segment of the href) -> href, as returned by the server */
	public java.util.Map<String, String> sumarioHrefs(JsonNode sentenciaDoc) {
		java.util.Map<String, String> map = new java.util.LinkedHashMap<>();
		for (JsonNode r : sentenciaDoc.path("relationships"))
			if ("sumario".equals(norm(text(r.path("rel"))))) {
				String href = text(r.path("href"));
				String id = lastSegment(href);
				if (id != null)
					map.put(id, href);
			}
		return map;
	}

	/* --------------------------------------------------------- sumario */

	public Sumario toSumario(String json) {
		return toSumario(read(json));
	}

	public Sumario toSumario(JsonNode doc) {

		Sumario s = new Sumario();
		s.setKbeeid(text(doc.path("externalId")));
		if (s.getKbeeid() != null) {
			int i = s.getKbeeid().indexOf('-');
			s.setPjsfid(i > 0 ? s.getKbeeid().substring(0, i) : s.getKbeeid());
		}

		String title = text(doc.path("title"));
		s.setTitle(title != null ? title : text(doc.path("displayName")));

		String texto = attr(doc, "Texto");
		if (texto == null)
			texto = attr(doc, "Sumario");
		s.setText(texto);
		s.setFecha(parseDate(attr(doc, "Fecha")));

		for (JsonNode v : classifierValues(doc, "Voz"))
			if (valueName(v) != null)
				s.getVoces().add(new Voz(valueName(v)));
		for (JsonNode v : classifierValues(doc, "Voces"))
			if (valueName(v) != null)
				s.getVoces().add(new Voz(valueName(v)));

		// materias: first level of each Voz
		for (JsonNode v : classifierValues(doc, "Voz")) {
			String m = materia(v);
			if (m != null && !s.getMaterias().contains(m))
				s.getMaterias().add(m);
		}

		// tipo: classifier "Tipo Sumario" = "Disidencia" -> VOTO_DISIDENCIA
		for (JsonNode v : classifierValues(doc, "Tipo Sumario"))
			if ("disidencia".equals(norm(valueName(v)))) {
				s.setTipo(TipoSumario.VOTO_DISIDENCIA);
				break;
			}

		// jueces that voted in disidencia
		if (s.getTipo() == TipoSumario.VOTO_DISIDENCIA)
			for (JsonNode v : classifierValues(doc, "Juez"))
				s.getJueces().add(toJuez(v));

		// parent sentencia when the externalId is missing: relationship "Fallo"
		if (s.getPjsfid() == null)
			for (String id : fallosIds(doc)) {
				s.setPjsfid(id);
				break;
			}

		return s;
	}

	/** pjsf ids of the sentencias (relationships "Fallo") a sumario belongs to */
	public List<String> fallosIds(JsonNode sumarioDoc) {
		List<String> ids = new ArrayList<>();
		for (JsonNode r : sumarioDoc.path("relationships"))
			if ("fallo".equals(norm(text(r.path("rel"))))) {
				String id = lastSegment(text(r.path("href")));
				if (id != null)
					ids.add(id);
			}
		return ids;
	}

	/** first level of the path of a Voz value, e.g. "Derecho penal" */
	private String materia(JsonNode voz) {
		for (JsonNode p : voz.path("path")) {
			String n = text(p.path("name"));
			if (n != null && !n.isBlank())
				return n.trim();
		}
		String subline = text(voz.path("subline"));
		if (subline != null) {
			String t = subline.replaceAll("<[^>]*>", "").trim();
			int i = t.indexOf("->");
			if (i > 0)
				t = t.substring(0, i).trim();
			if (!t.isEmpty())
				return t;
		}
		String n = valueName(voz);
		return n == null || n.isBlank() ? null : n.trim();
	}

	/* ------------------------------------------------------------ juez */

	private Juez toJuez(JsonNode value) {
		// formData.value.name has the form "Nombre, Apellido"; the Nombre/Apellido
		// attributes may contain debug text on some records
		String full = valueName(value);
		if (full != null) {
			int i = full.indexOf(',');
			if (i > 0)
				return new Juez(full.substring(0, i).trim(), full.substring(i + 1).trim());
			return new Juez(null, full.trim());
		}
		return new Juez(attr(value, "Nombre"), attr(value, "Apellido"));
	}

	/* --------------------------------------------------------- helpers */

	/** first value of the attribute with the given name (accent/case insensitive) */
	String attr(JsonNode node, String name) {
		for (JsonNode a : node.path("attributes"))
			if (norm(name).equals(norm(text(a.path("attribute").path("name")))))
				return firstValue(a);
		return null;
	}

	List<String> attrAll(JsonNode node, String name) {
		List<String> list = new ArrayList<>();
		for (JsonNode a : node.path("attributes"))
			if (norm(name).equals(norm(text(a.path("attribute").path("name")))))
				for (JsonNode v : a.path("values")) {
					String t = text(v.path("value"));
					if (t != null && !t.isBlank())
						list.add(t.trim());
				}
		return list;
	}

	List<JsonNode> classifierValues(JsonNode node, String name) {
		List<JsonNode> list = new ArrayList<>();
		for (JsonNode a : node.path("attributes"))
			if (norm(name).equals(norm(text(a.path("attribute").path("name")))))
				for (JsonNode v : a.path("values"))
					list.add(v);
		return list;
	}

	private String firstValue(JsonNode attribute) {
		for (JsonNode v : attribute.path("values")) {
			String t = text(v.path("value"));
			if (t != null && !t.isBlank())
				return t;
		}
		return null;
	}

	private String valueName(JsonNode classifierValue) {
		String n = text(classifierValue.path("formData").path("value").path("name"));
		return n != null ? n : text(classifierValue.path("value"));
	}

	private OffsetDateTime parseDate(String s) {
		if (s == null || s.length() < 10)
			return null;
		try {
			return LocalDate.parse(s.substring(0, 10)).atStartOfDay(settings.getDefaultZoneId()).toOffsetDateTime();
		} catch (Exception e) {
			logger.warn("Invalid date -> " + s);
			return null;
		}
	}

	private String lastSegment(String href) {
		if (href == null)
			return null;
		int i = href.lastIndexOf('/');
		return i >= 0 ? href.substring(i + 1) : href;
	}

	private String text(JsonNode n) {
		return (n == null || n.isMissingNode() || n.isNull()) ? null : n.asText();
	}

	/** lower case, without accents */
	private String norm(String s) {
		if (s == null)
			return null;
		return Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase().trim();
	}
}
