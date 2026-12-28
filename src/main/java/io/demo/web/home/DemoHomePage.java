package io.demo.web.home;

import java.net.ConnectException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import com.giffing.wicket.spring.boot.context.scan.WicketHomePage;

import io.demo.Logger;
import io.demo.model.Query;
import io.demo.model.RAGSentencia;
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.results.ResultsPanel;
import io.demo.web.event.SearchEvent;
import io.demo.web.page.BasePage;
import io.demo.web.page.DemoBasePage;
import io.demo.web.panel.GlobalFooterPanel;
import io.demo.web.panel.GlobalTopPanel;
import io.demo.web.panel.ObjectModel;
import io.demo.web.panel.SimpleHeaderPanel;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.breadcrumb.HREFBCElement;
import wktui.base.DummyBlockPanel;
import wktui.base.InvisiblePanel;
import wktui.base.UIEventListener;

/**
 * Home page of the demo del buscador juridico kbee. No login required.
 *
 *
 * 
 * User cache de consultas -> yes/no, deshabilitar el cache de consultas de
 * LegalSearchService Limpiar cache de consultas -> boton ajax -> reset de cache
 * de consultas de LegalSearchService
 * 
 * Maximo de resultados -> 1, 2, 5, 10, 20 ,30 selector, para ser usado por
 * resultsPanel para mostrar solo los primeros N resultados Ordenar el resultset
 * por fecha (mas reciente primero) -> checkbox, para ser usado por resultsPanel
 * para ordenar el resultset antes de mostrarlo
 * 
 * 
 * 
 *
 *
 *
 *
 * kbee-solr-api │ ├── Ollama :11434 │ └── qwen3-embedding:0.6b │ ├── Solr │ └──
 * Qwen Reranker :8000 └── Qwen3-Reranker-4B
 * 
 * 
 * 
 * 
 * con batch_size=8.
 *
 *
 *
 *
 * 
 * 
 * ----------
 *
 *
 *
 *
 * Terminal 1 — Reranker: cd ~/eclipse-workspace/qwenn-reranker source
 * .venv/bin/activate python -m uvicorn app:app --host 127.0.0.1 --port 8001
 * 
 * 
 * Terminal 2 — comprobar: curl http://127.0.0.1:8001/health
 *
 *
 * 
 * ollama list
 *
 *
 *
 *
 *
 *
 *
 *
 * http://127.0.0.1:11434
 *
 * Qwen3-Embedding 0.6B │ ├── Ollama.app ├── :11434 ├── M4 Max / Metal └── 1024
 * dimensiones
 *
 *
 *
 *
 *
 *
 *
 *
 *
 *
 *
 * 
 * -----
 *
 *
 * Comandos que realmente necesitás recordar Terminal 1 — Reranker: cd
 * ~/eclipse-workspace/qwenn-reranker source .venv/bin/activate python -m
 * uvicorn app:app --host 127.0.0.1 --port 8001 Terminal 2 — comprobar: curl
 * http://127.0.0.1:8001/health Ollama: ollama list
 * 
 * 
 * 
 * 
 * 
 * Embedding → http://127.0.0.1:11434 Reranker → http://127.0.0.1:8001 Solr → tu
 * instancia habitual
 *
 * 
 * https://lex.kbee.io/api/file/pjsf/pjsf/52783
 * 
 * 
 * 
 */
@WicketHomePage
@MountPath("/home")
public class DemoHomePage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DemoHomePage.class.getName());

	private GeneralSearchFormEditor searchFormEditor;
	private ResultsPanel<RAGSentencia> resultsPanel;

	private GlobalFooterPanel footerPanel;

	/**
	 * Container of the SearchFormEditor and the results panel (Ajax refresh
	 * target).
	 */
	private WebMarkupContainer container;

	private Panel pageHeader;

	/** Matomo trackSiteSearch script for a search executed on the first render. */
	private String initialSearchScript;

	public DemoHomePage() {
		this(new PageParameters());
	}
	
	public DemoHomePage(PageParameters parameters) {
		super(parameters);
	}
	

	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		Role role = ouser.get().getRole();

		if (role == null)
			return false;

		return true;

	}

	

	@Override
	public void addListeners() {

		add(new UIEventListener<SearchEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(SearchEvent event) {

				logger.debug("search event received -> " + event.toString());

				// execute the search and replace the results panel
				int total = executeSearch(event.getSearchText(), event.getDateRange(), event.getSubjectOption(), event.getJuez(), event.getReasoningEffortOption());

				// Matomo site search tracking (no-op if Matomo is not the active provider)
				if (total >= 0)
					trackSiteSearch(event.getTarget(), event.getSearchText(), event.getSubjectOption() != null ? event.getSubjectOption().getLabel() : null, total);

				// update the user's query history
				// getQueryHistoryService().record(event.getSearchText());

				// add the container to the target so the replaced results panel is refreshed
				event.getTarget().add(getContainer());
			}
		});
	}

	@Override
	protected String getToolbarTitle() {
		return getLabel("toolbartitle").getObject();
	}

	protected void initHeaderPanel() {
		try {
			Panel panel = createHeaderPanel();
			if (panel == null)
				pageHeader = new InvisiblePanel("page-header");
			else
				pageHeader = panel;

			addOrReplace(pageHeader);

		} catch (Exception e) {
			logger.error(e);
			addOrReplace(new ErrorPanel("page-header", e));
		}
	}

	protected Panel createHeaderPanel() {
		try {

			BreadCrumb<Void> bc = createBreadCrumb();
			// bc.addElement(new HREFBCElement("/home", Model.of("home")));

			SimpleHeaderPanel ph = new SimpleHeaderPanel("page-header", getOptionalSessionUserModel());
			ph.setBreadCrumb(bc);

			// bc.addElement(new BCElement(new
			// Model<String>(getModel().getObject().getDisplayname())));
			// JumboPageHeaderPanel<Candidate> ph = new
			// JumboPageHeaderPanel<Candidate>("page-header", getModel(), new
			// Model<String>(getModel().getObject().getDisplayname()));
			// ph.setHeaderCss("mb-0 pb-2 border-none");
			// ph.setIcon(Candidate.getIcon());
			// ph.setBreadCrumb(bc);
			// ph.setContext(getLabel("candidate"));
			// return (ph);

			return ph;

		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
	}

	public void onInitialize() {
		super.onInitialize();

		String name = getServerConfiguration().getAppName();
		add(new Label("appName", Model.of(name != null && !name.isBlank() ? name : "ANTECEDENTES JURISPRUDENCIALES")));

		container = new WebMarkupContainer("container");
		container.setOutputMarkupId(true);
		add(container);

		SearchFormContainerPanel searchFormContainerPanel = new SearchFormContainerPanel("searchform");
		searchFormEditor = searchFormContainerPanel.getEditor();
		container.add(searchFormContainerPanel);

		String query = getPageParameters().get("query").toOptionalString();

		if (query != null && !query.isEmpty()) {

			// restore the toolbar filters from the page parameters (query history)
			String drKey = getPageParameters().get("dateRange").toOptionalString();
			io.demo.results.DateRange dateRange = (drKey != null) ? io.demo.results.DateRange.fromKey(drKey)
					: io.demo.results.DateRange.fromOrdinal(getPageParameters().get("dateRangeOption").toInt(io.demo.results.DateRange.getDefault().ordinal()));

			io.demo.model.catalog.Materia subjectOption = getCatalogService().findMateria(getPageParameters().get("subjectId").toOptionalString());

			io.demo.model.catalog.Juez juez = getCatalogService().findJuez(getPageParameters().get("juezId").toOptionalString());

			io.demo.results.ReasoningEffortOption reasoningEffortOption = io.demo.results.ReasoningEffortOption
					.fromOrdinal(getPageParameters().get("reasoningEffortOption").toInt(io.demo.results.ReasoningEffortOption.getDefault().ordinal()));

			// set the toolbar selectors to the restored values
			searchFormEditor.setDateRange(dateRange);
			searchFormEditor.setSubjectOption(subjectOption);
			searchFormEditor.setJuez(juez);
			searchFormEditor.setReasoningEffortOption(reasoningEffortOption);
			searchFormEditor.setText(query);

			// the query is executed on this page load: collapse the search form
			searchFormEditor.setFormCollapsed(true);
			int total = -1;

			// query clicked in the server's recent queries: show the response
			// already downloaded, without executing the query on the server
			String auditId = getPageParameters().get("auditId").toOptionalString();
			if (auditId != null && !auditId.isEmpty())
				total = showStoredSearch(auditId, query);

			if (total < 0)
				total = executeSearch(query, dateRange, subjectOption, juez, reasoningEffortOption);

			if (total >= 0) {
				initialSearchScript = getTrackSiteSearchScript(query, subjectOption != null ? subjectOption.getLabel() : null, total);
			}

		} else {
			container.add(new InvisiblePanel("results"));
		}

	}

	public WebMarkupContainer getContainer() {
		return this.container;
	}

	@Override
	public void renderHead(org.apache.wicket.markup.head.IHeaderResponse response) {
		super.renderHead(response);
		// search coming from the "query" page parameter: track it on the first render
		if (initialSearchScript != null)
			response.render(org.apache.wicket.markup.head.OnDomReadyHeaderItem.forScript(initialSearchScript));
	}

	public int executeSearch(String searchText) {
		return executeSearch(searchText, null, null, null, null);
	}

	/**
	 * @return the number of results, or -1 if the search failed
	 */
	public int executeSearch(String searchText, io.demo.results.DateRange dateRange, io.demo.model.catalog.Materia subjectOption, io.demo.model.catalog.Juez juez, io.demo.results.ReasoningEffortOption reasoningEffortOption) {

		List<IModel<RAGSentencia>> list = new ArrayList<IModel<RAGSentencia>>();
		boolean exploreMore = false;

		// honor the user's preference on using the query cache
		boolean useCache = getSettingsService().isUseCacheQueries();

		// if (searchText == null || searchText.isEmpty()) {
		// searchText="Precedente sobre si puede rechazarse una demanda laboral por
		// incapacidad cuando no se acredita la incapacidad con prueba médica";

		// }

		try {
			ZoneId zoneId = ZoneId.systemDefault();
			OffsetDateTime fromDate = dateRange != null ? dateRange.getFrom(zoneId) : null;
			String subject = subjectOption != null ? subjectOption.getLabel() : null;

			io.demo.service.rag.QueryResponse qr = getLegalSearchService().search(searchText, fromDate, null, subject, getSessionUser().get(), getSessionId().orElse("no-session"), useCache, dateRange, subjectOption, juez,
					reasoningEffortOption);
			qr.getResults().forEach(item -> list.add(new Model<RAGSentencia>(item)));
			exploreMore = qr.isExploreMoreResults();
			
			
			list.forEach(item -> logger.debug("result -> " + item.getObject().getId() + " - " + item.getObject().getTitle()));
			

		} catch (Exception e) {
			// the RAG server could not be reached (and the query was not cached):
			// display an error panel in place of the results so the application
			// keeps working with cached queries/contents only
			logger.error(e, "search failed (RAG server unavailable?)");

			if (e.getCause() != null && e.getCause() instanceof ConnectException) {
				logger.error("RAG server connection refused. Check if the RAG server is running.");
				getContainer().addOrReplace(new ErrorPanel("results", Model.of("No se pudo ejecutar la búsqueda. Error de conexión al servidor de inferencias (" + e.getCause().getClass().getSimpleName() + ")")));

			} else {
				getContainer().addOrReplace(new ErrorPanel("results", e));
			}
			return -1;
		}

		resultsPanel = new ResultsPanel<RAGSentencia>("results", list);
		resultsPanel.setExploreMoreResults(exploreMore);

		// the RAG server already applied the subject (materia) filter: the subject
		// of each result does not necessarily equal the selected materia label
		// (e.g. sub-branches of the thesaurus), so it is not filtered again here
		resultsPanel.setClientFilters(false);

		String key = getQueryLogService().queryKey(searchText, dateRange, subjectOption, juez, reasoningEffortOption);

		Optional<Query> o = getQueryDBService().findByKey(key);

		showResults(o, dateRange, subjectOption, reasoningEffortOption);

		logQueryStat(o);

		// the judge becomes part of the user's history of recent judges
		try {
			getSessionUser().ifPresent(u -> ((io.demo.service.JuezHistoryService) io.demo.service.ServiceLocator.getInstance().getBean(io.demo.service.JuezHistoryService.class)).record(u, juez));
		} catch (Exception e) {
			logger.error(e, "could not record the judge history");
		}

		return list.size();
	}

	/**
	 * Logs one {@link io.demo.model.Stat} (action QUERY) for a query executed or
	 * opened by the user. The usage reports count these stats.
	 */
	private void logQueryStat(Optional<Query> o) {
		try {
			Optional<User> ou = getSessionUser();
			if (ou.isEmpty())
				return;

			String userAgent = null;
			org.apache.wicket.request.Request request = org.apache.wicket.request.cycle.RequestCycle.get().getRequest();
			if (request instanceof org.apache.wicket.protocol.http.servlet.ServletWebRequest sr)
				userAgent = ((jakarta.servlet.http.HttpServletRequest) sr.getContainerRequest()).getHeader("User-Agent");

			io.demo.service.LogVisitService service = (io.demo.service.LogVisitService) io.demo.service.ServiceLocator.getInstance().getBean(io.demo.service.LogVisitService.class);
			service.logQuery(ou.get().getId(), getSessionId().orElse(null), userAgent, o.map(Query::getId).orElse(null));

		} catch (Exception e) {
			logger.error(e, "could not log query stat");
		}
	}

	/**
	 * Displays the response already downloaded from the server for a recent query
	 * (no call to the RAG server).
	 *
	 * @return the number of results, or -1 if the stored response is not available
	 */
	public int showStoredSearch(String auditId, String searchText) {

		Optional<io.demo.service.rag.QueryResponse> stored = getLegalSearchService().openRecent(auditId, searchText, getSessionUser().orElse(null), getSessionId().orElse("no-session"));

		if (stored.isEmpty())
			return -1;

		io.demo.service.rag.RagResponse response = getLegalSearchService().getRecentQueriesService().getStoredResponse(auditId);
		io.demo.service.LegalSearchService.RecentOptions opts = getLegalSearchService().estimateRecentOptions(auditId);

		io.demo.results.DateRange dateRange = (opts != null) ? opts.dateRange() : null;

		Optional<Query> o = getLegalSearchService().findLoggedRecent(response, searchText, opts);

		// ResultsPanel requires a Query: if it could not be logged, fall back to a normal search
		if (o.isEmpty())
			return -1;

		List<IModel<RAGSentencia>> list = new ArrayList<IModel<RAGSentencia>>();
		stored.get().getResults().forEach(item -> list.add(new Model<RAGSentencia>(item)));

		resultsPanel = new ResultsPanel<RAGSentencia>("results", list);
		resultsPanel.setClientFilters(false);
		resultsPanel.setExploreMoreResults(stored.get().isExploreMoreResults());

		// toolbar values estimated from the parameters saved with the recent query
		io.demo.model.catalog.Materia subjectOption = null;
		io.demo.results.ReasoningEffortOption reasoningEffortOption = null;

		if (opts != null) {
			subjectOption = opts.materia();
			reasoningEffortOption = opts.effort();

			searchFormEditor.setDateRange(dateRange);
			searchFormEditor.setSubjectOption(subjectOption);
			searchFormEditor.setJuez(opts.juez());
			searchFormEditor.setReasoningEffortOption(reasoningEffortOption);
		}

		showResults(o, dateRange, subjectOption, reasoningEffortOption);

		logQueryStat(o);

		return list.size();
	}

	private void showResults(Optional<Query> o, io.demo.results.DateRange dateRange, io.demo.model.catalog.Materia subjectOption, io.demo.results.ReasoningEffortOption reasoningEffortOption) {

		if (o.isPresent()) {
			Query q = o.get();
			resultsPanel.setQueryModel(new ObjectModel<Query>(q));
		}

		resultsPanel.setDateRange(dateRange);
		resultsPanel.setSubjectOption(subjectOption);
		resultsPanel.setTotalOption(io.demo.results.TotalOption.getDefault());
		resultsPanel.setReasoningEffortOption(reasoningEffortOption);

		getContainer().addOrReplace(resultsPanel);
	}

	private io.demo.service.JudicialCatalogService getCatalogService() {
		return (io.demo.service.JudicialCatalogService) io.demo.service.ServiceLocator.getInstance().getBean(io.demo.service.JudicialCatalogService.class);
	}

	private Optional<String> getSessionId() {
		try {
			if (org.apache.wicket.Session.exists())
				return Optional.of(org.apache.wicket.Session.get().getId());
		} catch (Exception e) {
			logger.debug("no wicket session available");
		}
		return Optional.empty();
	}

}
