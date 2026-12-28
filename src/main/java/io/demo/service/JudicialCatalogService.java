package io.demo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.model.catalog.TipoDocumento;
import io.demo.service.rag.KbeeRAGClient;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * In-memory catalog of {@link Materia} (from the KBEE RAG Server thesaurus
 * roots) and {@link Juez} (members of the {@code juez} DataSet of the KBEE
 * server). Both lists are refreshed regularly in the background, so callers
 * never wait for the servers. If a refresh fails the previous list is kept.
 */
@Service
public class JudicialCatalogService extends BaseService {

	static private Logger logger = Logger.getLogger(JudicialCatalogService.class.getName());

	/** refresh period when the lists were loaded */
	private static final long REFRESH_MINUTES = 30;

	/** retry period while a list is still empty */
	private static final long RETRY_MINUTES = 1;

	/** document types offered (KBEE value, label), in this order */
	private static final String[][] TIPOS_DOCUMENTO = { { "Fallo", "Fallos" }, { "Sumario", "Sumarios" } };

	@Autowired
	private KbeeRAGClient kbeeRAGClient;

	@Autowired
	private KbeeService kbeeService;

	/** "Todos" is not included; see {@link #getMaterias()} */
	private volatile List<Materia> materias = List.of();
	private volatile List<Juez> jueces = List.of();
	private volatile List<TipoDocumento> tiposDocumento = List.of();

	private ScheduledExecutorService executor;

	public JudicialCatalogService(Settings settings, KbeeRAGClient kbeeRAGClient, KbeeService kbeeService) {
		super(settings);
		this.kbeeRAGClient = kbeeRAGClient;
		this.kbeeService = kbeeService;
	}

	@PostConstruct
	public void init() {
		executor = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread t = new Thread(r, "judicial-catalog-refresh");
			t.setDaemon(true);
			return t;
		});
		executor.execute(this::refreshLoop);
	}

	@PreDestroy
	public void stop() {
		if (executor != null)
			executor.shutdownNow();
	}

	/** Materias, with "Todos" as the first element. */
	public List<Materia> getMaterias() {
		List<Materia> list = new ArrayList<>(materias.size() + 1);
		list.add(Materia.TODOS);
		list.addAll(materias);
		return list;
	}

	/** Jueces, with "Todos" as the first element. */
	public List<Juez> getJueces() {
		List<Juez> list = new ArrayList<>(jueces.size() + 1);
		list.add(Juez.TODOS);
		list.addAll(jueces);
		return list;
	}

	/** Document types, with "Todos" as the first element. */
	public List<TipoDocumento> getTiposDocumento() {
		List<TipoDocumento> list = new ArrayList<>(tiposDocumento.size() + 1);
		list.add(TipoDocumento.TODOS);
		list.addAll(tiposDocumento);
		return list;
	}

	/** Ids of all the offered document types; empty if not loaded yet. */
	public List<String> getTipoDocumentoIds() {
		List<String> ids = new ArrayList<>();
		tiposDocumento.forEach(t -> ids.add(t.getId()));
		return ids;
	}

	/** The document type with the given id; "Todos" if null/blank/unknown. */
	public TipoDocumento findTipoDocumento(String id) {
		if (id != null && !id.isBlank())
			for (TipoDocumento t : tiposDocumento)
				if (t.getId().equals(id.trim()))
					return t;
		return TipoDocumento.TODOS;
	}

	/** The materia with the given id; "Todos" if null/blank/unknown. */
	public Materia findMateria(String id) {
		if (id != null && !id.isBlank())
			for (Materia m : materias)
				if (m.getId().equals(id.trim()))
					return m;
		return Materia.TODOS;
	}

	/** The materia with the given label (case-insensitive); "Todos" if unknown. */
	public Materia findMateriaByLabel(String label) {
		if (label != null)
			for (Materia m : materias)
				if (m.getLabel().equalsIgnoreCase(label.trim()))
					return m;
		return Materia.TODOS;
	}

	/** The juez with the given id; "Todos" if null/blank/unknown. */
	public Juez findJuez(String id) {
		if (id != null && !id.isBlank())
			for (Juez j : jueces)
				if (j.getId().equals(id.trim()))
					return j;
		return Juez.TODOS;
	}

	/**
	 * The juez with the given RAG name (as sent in the {@code judges} parameter,
	 * e.g. "Roberto Héctor, FALISTOCCO"); "Todos" if null/blank/unknown. When
	 * several names were joined with "; " the first one is used.
	 */
	public Juez findJuezByRagName(String ragName) {
		if (ragName != null && !ragName.isBlank()) {
			String name = ragName.trim();
			for (Juez j : jueces)
				if (j.getRagName() != null && j.getRagName().trim().equalsIgnoreCase(name))
					return j;
			int i = name.indexOf(';');
			if (i > 0)
				return findJuezByRagName(name.substring(0, i));
		}
		return Juez.TODOS;
	}

	private void refreshLoop() {
		long delay = REFRESH_MINUTES;
		try {
			refresh();
			if (materias.isEmpty() || jueces.isEmpty() || tiposDocumento.isEmpty())
				delay = RETRY_MINUTES;
		} catch (Throwable e) {
			// never let an exception cancel the periodic task
			logger.error(e, "judicial catalog refresh failed");
			delay = RETRY_MINUTES;
		}
		try {
			executor.schedule(this::refreshLoop, delay, TimeUnit.MINUTES);
		} catch (Exception e) {
			logger.debug("judicial catalog refresh not rescheduled -> " + e.getMessage());
		}
	}

	/** Reloads the lists; a list that could not be loaded is left unchanged. */
	public synchronized void refresh() {

		try {
			List<TipoDocumento> members = kbeeService.getTiposDocumento();
			if (members != null) {
				List<TipoDocumento> list = new ArrayList<>();
				for (String[] tipo : TIPOS_DOCUMENTO)
					members.stream().filter(m -> m.getName().equalsIgnoreCase(tipo[0])).findFirst()
							.ifPresent(m -> list.add(new TipoDocumento(m.getId(), m.getName(), tipo[1])));
				if (!list.isEmpty()) {
					this.tiposDocumento = List.copyOf(list);
					logger.debug("tipos documento loaded -> " + list.size());
				}
			}
		} catch (Exception e) {
			logger.error(e, "could not load tipos documento");
		}

		try {
			List<Materia> list = kbeeRAGClient.getMaterias();
			if (list != null && !list.isEmpty()) {
				list.sort((a, b) -> java.text.Normalizer.normalize(a.getLabel(), java.text.Normalizer.Form.NFD).compareToIgnoreCase(java.text.Normalizer.normalize(b.getLabel(), java.text.Normalizer.Form.NFD)));
				this.materias = List.copyOf(list);
				logger.debug("materias loaded -> " + list.size());
			}
		} catch (Exception e) {
			logger.error(e, "could not load materias");
		}

		try {
			List<Juez> list = kbeeService.getJueces();
			if (list != null && !list.isEmpty()) {
				//list.sort((a, b) -> a.getDisplayName().compareToIgnoreCase(b.getDisplayName()));
				list.sort((a, b) -> a. getApellidoNombre().compareToIgnoreCase(b.getApellidoNombre()));
				
				
				this.jueces = new ArrayList<>();
				list.forEach( i -> {if (! (i.getApellido() == null || i.getApellido().isBlank()))  {
								this.jueces.add(i);
						}
				});
					
				
				// this.jueces.forEach( i -> logger.debug("juez -> " + i.getId() + " - " + i.getApellidoNombre()));
				
				logger.debug("jueces loaded -> " + list.size());
			}
		} catch (Exception e) {
			logger.error(e, "could not load jueces");
		}
	}
}
