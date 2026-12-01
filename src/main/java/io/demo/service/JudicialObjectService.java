package io.demo.service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;

import io.demo.Logger;
import io.demo.judicial.KbeeJudicialMapper;
import io.demo.judicial.Sentencia;
import io.demo.judicial.Sumario;
import io.demo.model.db.service.SentenciaKBDBService;
import io.demo.model.db.service.SumarioKBDBService;
import io.demo.model.kb.SentenciaKB;
import io.demo.model.kb.SumarioKB;
import io.demo.util.Check;

/**
 * Access point for the judicial objects ({@link Sentencia}, {@link Sumario}).
 * <p>
 * Flow: database -> (if missing) KBEE server -> store in database -> build the
 * in-memory object from the stored json. Returned objects are read only for the
 * clients, so they can be cached (e.g. Caffeine) in the future.
 * </p>
 */
@Service
public class JudicialObjectService extends BaseService {

	static private Logger logger = Logger.getLogger(JudicialObjectService.class.getName());

	private final KbeeService kbeeService;
	private final KbeeJudicialMapper mapper;
	private final SentenciaKBDBService sentenciaDB;
	private final SumarioKBDBService sumarioDB;

	public JudicialObjectService(Settings settings, KbeeService kbeeService, KbeeJudicialMapper mapper, SentenciaKBDBService sentenciaDB, SumarioKBDBService sumarioDB) {
		super(settings);
		this.kbeeService = kbeeService;
		this.mapper = mapper;
		this.sentenciaDB = sentenciaDB;
		this.sumarioDB = sumarioDB;
	}

	/**
	 * @param pjsfid PJSF document id, e.g. "52783"
	 */
	public Optional<Sentencia> getSentencia(String pjsfid) {

		Check.requireNonNull(pjsfid, "pjsfid is null");

		Optional<SentenciaKB> kb = sentenciaDB.findByPjsfid(pjsfid);
		if (kb.isEmpty())
			kb = fetchSentencia(pjsfid);
		if (kb.isEmpty())
			return Optional.empty();

		Sentencia s = mapper.toSentencia(kb.get().getJsonsentencia());
		s.setPjsfid(pjsfid);

		// sumarios: those related to the sentencia (a sumario may belong to
		// several fallos) plus those stored with this pjsfid
		java.util.Map<String, SumarioKB> found = new java.util.LinkedHashMap<>();
		java.util.Map<String, String> hrefs = mapper.sumarioHrefs(mapper.read(kb.get().getJsonsentencia()));
		for (java.util.Map.Entry<String, String> h : hrefs.entrySet()) {
			String sid = h.getKey();
			Optional<SumarioKB> sk = sumarioDB.findByKbeeid(sid);
			if (sk.isEmpty())
				sk = fetchSumario(sid, h.getValue());
			sk.ifPresent(x -> found.put(sid, x));
		}
		for (SumarioKB sk : sumarioDB.findByPjsfid(pjsfid))
			found.putIfAbsent(sk.getKbeeid(), sk);

		List<Sumario> sumarios = new ArrayList<>();
		for (java.util.Map.Entry<String, SumarioKB> e : found.entrySet()) {
			Sumario su = mapper.toSumario(e.getValue().getJsontexto());
			if (su.getKbeeid() == null)
				su.setKbeeid(e.getKey());
			sumarios.add(su);
		}
		sumarios.sort(Comparator.comparingInt(su -> suffix(su.getKbeeid())));
		s.setSumarios(sumarios);

		return Optional.of(s);
	}

	/**
	 * @param kbeeid KBEE external id of the sumario, e.g. "52783-5"
	 */
	public Optional<Sumario> getSumario(String kbeeid) {

		Check.requireNonNull(kbeeid, "kbeeid is null");

		Optional<SumarioKB> kb = sumarioDB.findByKbeeid(kbeeid);
		if (kb.isEmpty())
			kb = fetchSumario(kbeeid);
		return kb.map(k -> mapper.toSumario(k.getJsontexto()));
	}

	/* ---------------------------------------------------------- private */

	private Optional<SentenciaKB> fetchSentencia(String pjsfid) {
		try {
			String json = kbeeService.getFileJson(pjsfid);
			if (json == null)
				return Optional.empty();

			JsonNode doc = mapper.read(json);

			if (!mapper.isSentencia(doc)) {
				logger.warn("KBEE document is not a sentencia -> " + pjsfid);
				return Optional.empty();
			}

			Sentencia s = mapper.toSentencia(doc);

			SentenciaKB kb = new SentenciaKB();
			kb.setPjsfid(pjsfid);
			kb.setKbeeid(s.getKbeeid());
			kb.setCaratula(s.getCaratula());
			kb.setTexto(s.getTexto());
			kb.setResumen(s.getResumen() != null ? s.getResumen().getText() : null);
			kb.setResumeninference(s.getResumen() != null ? s.getResumen().getInferenceEngine() : null);
			kb.setFecha(s.getFecha());
			kb.setJsonsentencia(json);
			kb = sentenciaDB.save(kb);

			for (java.util.Map.Entry<String, String> h : mapper.sumarioHrefs(doc).entrySet())
				if (sumarioDB.findByKbeeid(h.getKey()).isEmpty())
					fetchSumario(h.getKey(), h.getValue());

			return Optional.of(kb);

		} catch (Exception e) {
			logger.error(e, "Error retrieving sentencia from KBEE -> " + pjsfid);
			return Optional.empty();
		}
	}

	private Optional<SumarioKB> fetchSumario(String kbeeid) {
		return fetchSumario(kbeeid, null);
	}

	/**
	 * @param href href of the relationship (used when the sumario has no
	 *             externalId, e.g. "file/51204/517082")
	 */
	private Optional<SumarioKB> fetchSumario(String kbeeid, String href) {
		try {
			String json = kbeeService.getFileJson(kbeeid);
			if (json == null && href != null)
				json = kbeeService.getFileJsonByHref(href);
			if (json == null)
				return Optional.empty();

			JsonNode doc = mapper.read(json);

			if (!mapper.isSumario(doc)) {
				logger.warn("KBEE document is not a sumario -> " + kbeeid);
				return Optional.empty();
			}

			Sumario s = mapper.toSumario(doc);

			SumarioKB kb = new SumarioKB();
			kb.setKbeeid(kbeeid);
			kb.setPjsfid(s.getPjsfid());
			kb.setTexto(s.getText());
			kb.setInference(s.getInferenceEngine());
			kb.setTipo(s.getTipo());
			kb.setJsontexto(json);
			return Optional.of(sumarioDB.save(kb));

		} catch (Exception e) {
			logger.error(e, "Error retrieving sumario from KBEE -> " + kbeeid);
			return Optional.empty();
		}
	}

	/** JSON list of {name, lastname} */
	private String juecesJson(List<io.demo.judicial.Juez> jueces) throws Exception {
		List<java.util.Map<String, String>> list = new ArrayList<>();
		for (io.demo.judicial.Juez j : jueces) {
			java.util.Map<String, String> m = new java.util.LinkedHashMap<>();
			m.put("name", j.getName());
			m.put("lastname", j.getLastname());
			list.add(m);
		}
		return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(list);
	}

	/** numeric suffix of "52783-5" -> 5 */
	private int suffix(String kbeeid) {
		try {
			return Integer.parseInt(kbeeid.substring(kbeeid.lastIndexOf('-') + 1));
		} catch (Exception e) {
			return Integer.MAX_VALUE;
		}
	}
}
