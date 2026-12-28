package io.demo.web.home;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.model.util.ListModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.util.visit.IVisit;
import org.apache.wicket.util.visit.IVisitor;

import io.wktui.form.Form;
import io.wktui.form.FormState;
import io.wktui.form.button.EditButtons;
import io.wktui.form.button.SubmitButton;
import io.wktui.form.field.BooleanField;
import io.wktui.form.field.ChoiceField;
import io.wktui.form.field.Field;

import io.wktui.form.field.OffsetDateTimeField;
import io.wktui.form.field.StaticTextField;
import io.wktui.form.field.TextAreaField;
import io.wktui.form.field.TextField;
import io.wktui.nav.toolbar.AjaxButtonToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import io.wktui.struct.list.ListPanel;
import io.demo.Logger;
import io.demo.model.db.service.QueryDBService;
import io.demo.results.DateRange;
import io.demo.results.ReasoningEffortOption;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.service.JudicialCatalogService;
import io.demo.service.JuezHistoryService;
import io.demo.web.component.DropdownSelectorWithHistory;
import io.demo.service.QueryHistoryService;
import io.demo.service.QueryLogService;
import io.demo.service.RecentQueriesService;
import io.demo.service.ServiceLocator;
import io.demo.service.UserSettingsService;
import io.demo.service.rag.KbeeRAGClient;
import io.demo.web.event.SearchEvent;
import io.wktui.editor.ObjectUpdateEvent;
import io.wktui.error.AlertPanel;
import io.wktui.error.SimpleAlertRow;
import io.wktui.event.MenuAjaxEvent;
import wktui.base.InvisiblePanel;

/**
 * 
 * 
 * - ID o Carátula del fallo - Dentro del texto del fallo - Tribunal - Juez -
 * Voto en disidencia [Todos, en disidencia, en mayoria] - Referencia Normativa
 * o jurisprudencial [Todos, con referencia, sin referencia]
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
 */
public class SearchFormSemanticEditor extends ObjectEditor<String> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(SearchFormSemanticEditor.class.getName());

	private TextAreaField<String> textField;

	private boolean submitted = false;

	/** true when the search form container is collapsed (hidden) */
	private boolean formCollapsed = false;

	/** true once a search was executed: the expand/collapse link is displayed */
	private boolean searchExecuted = false;

	/** container of the search form, the history panels and the messages */
	private WebMarkupContainer searchFormContainer;
	private String text;

	//private ListPanel<io.demo.model.Query> historyPanel;

	/** Container of the history section, collapsed by default. */
	private WebMarkupContainer historyContainer;

	/** Whether the history section is expanded. Collapsed by default. */
	private boolean historyVisible = false;

	/**
	 * Container of the recent queries saved on the RAG server (collapsed by
	 * default).
	 */
	private WebMarkupContainer serverHistoryContainer;

	private boolean serverHistoryVisible = false;

	/** true -> "Mis consultas" tab, false -> "Todas" tab */
	private boolean serverMineTab = false;

	/** recent queries from the RAG server, as light serializable items */
	private List<ServerQueryItem> serverItems = new ArrayList<>();

	/**
	 * Light view of a {@link io.demo.service.rag.SearchAuditResponse}, safe to keep
	 * in the session.
	 */
	private record ServerQueryItem(String id, String question, String user, String date, String range, String result) implements java.io.Serializable {
	}

	/** toolbar selections passed to the ResultsPanel with the SearchEvent */
	private DateRange dateRange = DateRange.getDefault();
	private Materia subjectOption = Materia.getDefault();
	private Juez juez = Juez.getDefault();
	private ReasoningEffortOption reasoningEffortOption = ReasoningEffortOption.getDefault();

	public SearchFormSemanticEditor(String id) {
		this(id, Model.of(new String()));
	}

	public SearchFormSemanticEditor(String id, IModel<String> model) {
		super(id, model);
		this.setOutputMarkupId(true);
		// defaults saved on the ServerConfiguration (setters may override them later)
		try {
			io.demo.model.ServerConfiguration cfg = ((io.demo.model.db.service.ServerConfigurationDBService) ServiceLocator.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class)).getCachedConfiguration();
			this.dateRange = DateRange.fromKey(cfg.getDateRangeDefault());
			this.reasoningEffortOption = ReasoningEffortOption.fromKey(cfg.getReasoningEffortDefault());
		} catch (Exception e) {
			logger.error(e);
		}
	}

	public DateRange getDateRange() {
		return dateRange;
	}

	public void setDateRange(DateRange dateRange) {
		this.dateRange = dateRange;
	}

	public Juez getJuez() {
		return juez != null ? juez : Juez.getDefault();
	}

	public void setJuez(Juez juez) {
		this.juez = (juez != null) ? juez : Juez.getDefault();
	}

	protected JudicialCatalogService getCatalogService() {
		return (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
	}

	public Materia getSubjectOption() {
		return subjectOption;
	}

	public void setSubjectOption(Materia subjectOption) {
		this.subjectOption = (subjectOption != null) ? subjectOption : Materia.getDefault();
	}

	public ReasoningEffortOption getReasoningEffortOption() {
		return reasoningEffortOption;
	}

	public void setReasoningEffortOption(ReasoningEffortOption reasoningEffortOption) {
		this.reasoningEffortOption = reasoningEffortOption;
	}

	public String getText() {
		return text;
	}

	/** collapses (or expands) the search form; a link reopens it when collapsed */
	public void setFormCollapsed(boolean formCollapsed) {
		this.formCollapsed = formCollapsed;
		if (formCollapsed)
			this.searchExecuted = true;
	}

	public void setText(String text) {
		this.text = text;
	}

	@Override
	public void onDetach() {
		super.onDetach();

	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		// setUpModel();

		this.searchFormContainer = new WebMarkupContainer("searchFormContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !formCollapsed;
			}
		};
		this.searchFormContainer.setOutputMarkupPlaceholderTag(true);
		add(this.searchFormContainer);

		/**
		this.historyContainer = new WebMarkupContainer("historyContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return historyVisible;
			}
		};
		this.historyContainer.setOutputMarkupPlaceholderTag(true);
		this.searchFormContainer.add(this.historyContainer);

		historyPanel = new ListPanel<io.demo.model.Query>("history", getHistoryModel()) {

			@Override
			public IModel<String> getItemLabel(IModel<io.demo.model.Query> model) {
				return Model.of(model.getObject().getQuery());
			}

			@Override
			public void onClick(IModel<io.demo.model.Query> model) {
				SearchFormEditor.this.onSearchHistory(model);
			}

			@Override
			protected String getListGroupItemCss() {
				return "list-group-item  border-0";
			}
		};

		historyPanel.setHasExpander(false);

		historyPanel.setItemMenu(false);
		historyPanel.setSettings(false);
		historyPanel.setToolbarVisible(false);

		this.historyContainer.add(historyPanel);
*/
		
		searchFormContainer.add(new InvisiblePanel("error"));
		searchFormContainer.add(new InvisiblePanel("success"));

		Form<String> form = new Form<String>("searchForm", getModel());

		form.setOutputMarkupId(true);
		searchFormContainer.add(form);
		setForm(form);

		// link that expands / collapses the search form container (displayed
		// once a search was executed)
		WebMarkupContainer openContainer = new WebMarkupContainer("openContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return searchExecuted;
			}
		};
		openContainer.setOutputMarkupPlaceholderTag(true);
		AjaxLink<Void> openForm = new AjaxLink<Void>("openForm") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				formCollapsed = !formCollapsed;
				target.add(SearchFormSemanticEditor.this);
			}
		};
		openForm.add(new Label("openFormLabel", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return formCollapsed ? "Abrir formulario de búsqueda" : "Cerrar formulario de búsqueda";
			}
		}));
		openContainer.add(openForm);
		add(openContainer);

		// --- toolbar: Período / Materia / Máx (above the "Consulta" field) ---

		org.apache.wicket.markup.html.form.DropDownChoice<DateRange> dates = new org.apache.wicket.markup.html.form.DropDownChoice<DateRange>("daterange", new PropertyModel<DateRange>(this, "dateRange"),
				java.util.Arrays.asList(DateRange.values()), new org.apache.wicket.markup.html.form.ChoiceRenderer<DateRange>("label"));
		getForm().add(dates);
		addUpdatingBehavior(dates);

		org.apache.wicket.markup.html.form.DropDownChoice<Materia> subject = new org.apache.wicket.markup.html.form.DropDownChoice<Materia>("subject", new PropertyModel<Materia>(this, "subjectOption"),
				new org.apache.wicket.model.LoadableDetachableModel<List<Materia>>() {
					private static final long serialVersionUID = 1L;

					@Override
					protected List<Materia> load() {
						return getCatalogService().getMaterias();
					}
				}, new org.apache.wicket.markup.html.form.ChoiceRenderer<Materia>("label"));
		getForm().add(subject);
		addUpdatingBehavior(subject);

		// judge selector with the user's 5 most recent choices below it
		getForm().add(new DropdownSelectorWithHistory<Juez>("juez", new PropertyModel<Juez>(this, "juez"), new org.apache.wicket.model.LoadableDetachableModel<List<Juez>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<Juez> load() {
				return getCatalogService().getJueces();
			}
		}, new org.apache.wicket.model.LoadableDetachableModel<List<Juez>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<Juez> load() {
				List<Juez> list = new ArrayList<>();
				try {
					Optional<io.demo.model.User> u = getSessionUser();
					if (u.isPresent()) {
						JuezHistoryService hs = (JuezHistoryService) ServiceLocator.getInstance().getBean(JuezHistoryService.class);
						for (String id : hs.getRecentIds(u.get())) {
							Juez j = getCatalogService().findJuez(id);
							if (!j.isTodos())
								list.add(j);
						}
					}
				} catch (Exception e) {
					logger.error(e);
				}
				return list;
			}
		}, "ApellidoNombre"));

		org.apache.wicket.markup.html.form.DropDownChoice<ReasoningEffortOption> effort = new org.apache.wicket.markup.html.form.DropDownChoice<ReasoningEffortOption>("reasoningeffort",
				new PropertyModel<ReasoningEffortOption>(this, "reasoningEffortOption"), java.util.Arrays.asList(ReasoningEffortOption.values()), new org.apache.wicket.markup.html.form.ChoiceRenderer<ReasoningEffortOption>("label"));
		getForm().add(effort);
		addUpdatingBehavior(effort);

		// --- alert displayed at the bottom when the RAG server is not accessible ---
		searchFormContainer.addOrReplace(new AlertPanel<Void>("ragAlert", AlertPanel.DANGER, getLabel("rag-not-available")) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !getRAGClient().isAvailable();
			}
		});

		textField = new TextAreaField<String>("text", getTextModel(), getLabel("text"), 9);

		getForm().add(textField);

		SubmitButton<String> sm = new SubmitButton<String>("send", getModel(), getForm()) {

			private static final long serialVersionUID = 1L;

			@Override
			public void onSubmit(AjaxRequestTarget target) {
				SearchFormSemanticEditor.this.onSave(target);
			}

			@Override
			public boolean isVisible() {
				return !submitted;
			}

			@Override
			public boolean isEnabled() {
				return true;
			}

			public IModel<String> getLabel() {
				return getLabel("submit");
			}

			@Override
			public String getRowCss() {
				return "d-inline-block float-left";
			}

			@Override
			public String getColCss() {
				return "d-inline-block float-left";
			}

			@Override
			public String getSaveCss() {
				return "btn btn-primary btn-md";
			}
		};

		getForm().add(sm);

		// link to expand/collapse the recent queries panel

	 
		edit();

		form.updateModel();
		form.updateReload();
		form.visitChildren(Field.class, new IVisitor<Field<?>, Void>() {
			@Override
			public void component(Field<?> field, IVisit<Void> visit) {
				field.editOn();
			}
		});

		;

	}

	/** Updates the model on every change, so the selection is never lost on submit. */
	private void addUpdatingBehavior(org.apache.wicket.markup.html.form.FormComponent<?> c) {
		c.add(new org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				// model already updated
			}
		});
	}

	/**
	 * Loads the recent queries for the selected tab from the local cache of
	 * {@link RecentQueriesService} (no call to the RAG server).
	
	private void loadServerItems() {

		int max = getUserSettingsService().getMaxHistory();

		RecentQueriesService service = (RecentQueriesService) ServiceLocator.getInstance().getBean(RecentQueriesService.class);

		List<RecentQueriesService.RecentQuery> list;

		if (serverMineTab) {
			// temporary: the session user name is the userId
			String username = getSessionUser().map(u -> u.getUsername()).orElse(null);
			list = service.getMyRecentServerQueries(username, max);
		} else {
			list = service.getRecentServerQueries(max);
		}

		java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

		List<ServerQueryItem> items = new ArrayList<>();
		ZoneId zid = ZoneId.systemDefault();
		try {
			String z = getSessionUser().map(u -> u.getZoneId()).orElse(null);
			if (z != null)
				zid = ZoneId.of(z);
		} catch (Exception e) {
			logger.error(e);
		}

		for (RecentQueriesService.RecentQuery r : list) {

			String date = r.startedAt() != null ? r.startedAt().atZoneSameInstant(
					zid
					).format(fmt) : "";
			String range = DateRange.estimate(r.parameters() != null ? r.parameters().get("fromDate") : null, r.startedAt()).getLabel();
			items.add(new ServerQueryItem(r.id(), r.question(), r.userId(), date, range, r.result()));
		}
		this.serverItems = items;
	}
	 */

	protected void onSearchServerHistory(String auditId, String question) {
		PageParameters params = new PageParameters();
		params.add("query", question);
		// lets DemoHomePage show the response already downloaded from the server
		if (auditId != null)
			params.add("auditId", auditId);
		setResponsePage(new DemoHomePage(params));
	}

	/**
	private List<IModel<io.demo.model.Query>> getHistoryModel() {

		List<IModel<io.demo.model.Query>> models = new ArrayList<>();

		// limit the history to the max configured by the user
		int max = getUserSettingsService().getMaxHistory();

		// use detachable models keyed by id so the JPA entities (with their
		// results JSON and lazy proxies) are never serialized into the session
		getQueryDBService().getRecent(max).forEach(query -> {
			models.add(new QueryModel(query));
		});

		return models;
	}

*/
	
	/**
	 * LoadableDetachableModel for a {@link io.demo.model.Query}: only the id is
	 * kept across requests; the entity is reloaded from the database on demand and
	 * released by Wicket's detach mechanism at the end of the request.
	
	private static class QueryModel extends org.apache.wicket.model.LoadableDetachableModel<io.demo.model.Query> {

		private static final long serialVersionUID = 1L;

		private final Long id;

		QueryModel(io.demo.model.Query query) {
			super(query);
			this.id = query.getId();
		}

		@Override
		protected io.demo.model.Query load() {
			QueryDBService service = (QueryDBService) ServiceLocator.getInstance().getBean(QueryDBService.class);
			return service.findById(id).orElse(null);
		}
	}
 */
	private IModel<String> getTextModel() {
		return new PropertyModel<String>(this, "text");
	}

	protected KbeeRAGClient getRAGClient() {
		return (KbeeRAGClient) ServiceLocator.getInstance().getBean(KbeeRAGClient.class);
	}

	@SuppressWarnings("unused")
	private void setTextModel(IModel<String> model) {
		this.textField.setModel(model);
	}

	 

	protected void onSave(AjaxRequestTarget target) {

		try {

			// getForm().setFormState(FormState.VIEW);
			getForm().updateReload();

			target.add(this);

			if (getText() == null || getText().trim().isEmpty()) {
				searchFormContainer.addOrReplace(new SimpleAlertRow<String>("error", Model.of("Debe ingresar un texto para buscar")));
				target.add(this);
				return;
			}

			
			// fire the SearchEvent; DemoHomePage listens to it, executes the
			// search, updates the user's history and refreshes the results
			fireScanAll(new SearchEvent(getText(), getDateRange(), getSubjectOption(), getJuez(), getReasoningEffortOption(), target));

			//refreshHistoryPanel();

			// search executed: collapse the search form container; the link
			// expands / collapses it
			setFormCollapsed(true);

		} catch (Exception e) {
			logger.error(e);
			searchFormContainer.addOrReplace(new SimpleAlertRow<Void>("error", e));
		}
		target.add(this);
	}

	/** Rebuilds the history panel so it reflects the current query history. 
	public void refreshHistoryPanel() {

		ListPanel<io.demo.model.Query> panel = new ListPanel<io.demo.model.Query>("history", getHistoryModel()) {

			@Override
			public IModel<String> getItemLabel(IModel<io.demo.model.Query> model) {
				return Model.of(model.getObject().getQuery());
			}

			@Override
			public void onClick(IModel<io.demo.model.Query> model) {
				SearchFormEditor.this.onSearchHistory(model);
			}

			// @Override
			// protected String getListGroupItemCss() {
			// return "list-group-item border-0";
			// }
		};

		panel.setBorder(true);
		panel.setHasExpander(false);
		panel.setItemMenu(false);
		panel.setSettings(false);
		panel.setToolbarVisible(false);
		historyPanel = panel;
		this.historyContainer.addOrReplace(historyPanel);
	}}*/

	/*
	protected void onSearchHistory(IModel<io.demo.model.Query> model) {

		io.demo.model.Query logged = model.getObject();

		PageParameters params = new PageParameters();
		params.add("query", logged.getQuery());

		// pass the toolbar filters saved with the query so DemoHomePage can
		// restore the selectors and re-run the search with the same options
		params.add("dateRange", logged.resolveDateRange().getKey());
		if (logged.getSubjectId() != null)
			params.add("subjectId", logged.getSubjectId());
		if (logged.getJuezId() != null)
			params.add("juezId", logged.getJuezId());
		params.add("reasoningEffortOption", String.valueOf(logged.getReasoningEffortOption()));

		logger.debug(model.getObject().toString());
		setResponsePage(new DemoHomePage(params));

	}
	*/

	protected void onCancel(AjaxRequestTarget target) {
		getForm().setFormState(FormState.VIEW);
		target.add(getForm());
	}

	protected void onEdit(AjaxRequestTarget target) {
		super.edit(target);
		target.add(this);
	}

}
