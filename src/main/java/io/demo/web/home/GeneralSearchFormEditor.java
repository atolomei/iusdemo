package io.demo.web.home;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.FormComponent;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.util.visit.IVisit;
import org.apache.wicket.util.visit.IVisitor;

import io.demo.Logger;
import io.demo.model.User;
import io.demo.model.UserPreferences;
import io.demo.model.db.service.UserPreferencesDBService;
import io.demo.model.db.service.UserSelectionsDBService;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.model.catalog.TipoDocumento;
import io.demo.results.DateRange;
import io.demo.results.ReasoningEffortOption;
import io.demo.service.JudicialCatalogService;
import io.demo.service.JuezHistoryService;
import io.demo.service.ServiceLocator;
import io.demo.service.rag.KbeeRAGClient;
import io.demo.web.component.DropdownSelectorWithHistory;
import io.demo.web.event.SearchEvent;
import io.demo.web.search.SearchPage;
import io.wktui.error.AlertPanel;
import io.wktui.error.SimpleAlertRow;
import io.wktui.form.Form;
import io.wktui.form.button.SubmitButton;
import io.wktui.form.field.Field;
import io.wktui.form.field.TextAreaField;
import kbee.api.model.ApiSearch;
import kbee.api.model.ApiSearchOptions;
import wktui.base.InvisiblePanel;

/**
 * General search form: Búsqueda (semántica / textual) / Período / Materia / Juez
 * / Tipo (only textual) / Nivel de análisis (only semantic) / Consulta.
 * <ul>
 * <li>semantic: fires a {@link SearchEvent}</li>
 * <li>textual: opens the {@link SearchPage} with a lexical
 * {@link ApiSearch}</li>
 * </ul>
 */
public class GeneralSearchFormEditor extends ObjectEditor<String> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(GeneralSearchFormEditor.class.getName());

	public static final String SITE = "pjsf";

	public enum SearchType {

		SEMANTIC("Semántica"), TEXTUAL("Textual");

		private final String label;

		SearchType(String label) {
			this.label = label;
		}

		public String getLabel() {
			return label;
		}
	}

	private SearchType searchType = SearchType.TEXTUAL;
	private DateRange dateRange = DateRange.getDefault();
	private Materia subjectOption = Materia.getDefault();
	private Juez juez = Juez.getDefault();
	private TipoDocumento tipoDocumento = TipoDocumento.getDefault();
	private ReasoningEffortOption reasoningEffortOption = ReasoningEffortOption.getDefault();
	private String text;

	/** true when the search form is collapsed (hidden) */
	private boolean formCollapsed = false;
	/** true once a search was executed: the expand / collapse link is displayed */
	private boolean searchExecuted = false;

	private WebMarkupContainer searchFormContainer;

	public GeneralSearchFormEditor(String id) {
		this(id, Model.of(new String()));
	}

	public GeneralSearchFormEditor(String id, IModel<String> model) {
		super(id, model);
		setOutputMarkupId(true);
		// defaults saved on the ServerConfiguration (setters may override them later)
		try {
			io.demo.model.ServerConfiguration cfg = ((io.demo.model.db.service.ServerConfigurationDBService) ServiceLocator.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class)).getCachedConfiguration();
			this.dateRange = DateRange.fromKey(cfg.getDateRangeDefault());
			this.reasoningEffortOption = ReasoningEffortOption.fromKey(cfg.getReasoningEffortDefault());
			if (cfg.getSearchTypeDefault() != null)
				this.searchType = cfg.getSearchTypeDefault().equals("semantic") ? SearchType.SEMANTIC : SearchType.TEXTUAL;
		} catch (Exception e) {
			logger.error(e);
		}
	}

	public SearchType getSearchType() {
		return searchType;
	}

	public void setSearchType(SearchType searchType) {
		this.searchType = (searchType != null) ? searchType : SearchType.SEMANTIC;
	}

	public boolean isSemantic() {
		return searchType == SearchType.SEMANTIC;
	}

	public DateRange getDateRange() {
		return dateRange;
	}

	public void setDateRange(DateRange dateRange) {
		this.dateRange = (dateRange != null) ? dateRange : DateRange.getDefault();
	}

	public Materia getSubjectOption() {
		return subjectOption;
	}

	public void setSubjectOption(Materia subjectOption) {
		this.subjectOption = (subjectOption != null) ? subjectOption : Materia.getDefault();
	}

	public Juez getJuez() {
		return juez != null ? juez : Juez.getDefault();
	}

	public void setJuez(Juez juez) {
		this.juez = (juez != null) ? juez : Juez.getDefault();
	}

	public TipoDocumento getTipoDocumento() {
		return tipoDocumento != null ? tipoDocumento : TipoDocumento.getDefault();
	}

	public void setTipoDocumento(TipoDocumento tipoDocumento) {
		this.tipoDocumento = (tipoDocumento != null) ? tipoDocumento : TipoDocumento.getDefault();
	}

	public ReasoningEffortOption getReasoningEffortOption() {
		return reasoningEffortOption;
	}

	public void setReasoningEffortOption(ReasoningEffortOption reasoningEffortOption) {
		this.reasoningEffortOption = (reasoningEffortOption != null) ? reasoningEffortOption : ReasoningEffortOption.getDefault();
	}

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	/** collapses (or expands) the search form; a link reopens it when collapsed */
	public void setFormCollapsed(boolean formCollapsed) {
		this.formCollapsed = formCollapsed;
		if (formCollapsed)
			this.searchExecuted = true;
	}

	protected JudicialCatalogService getCatalogService() {
		return (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
	}

	protected KbeeRAGClient getRAGClient() {
		return (KbeeRAGClient) ServiceLocator.getInstance().getBean(KbeeRAGClient.class);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		// done here so values set later (e.g. from the page parameters) take priority
		loadUserValues();

		searchFormContainer = new WebMarkupContainer("searchFormContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !formCollapsed;
			}
		};
		searchFormContainer.setOutputMarkupPlaceholderTag(true);
		add(searchFormContainer);

		searchFormContainer.add(new InvisiblePanel("success"));
		searchFormContainer.add(new InvisiblePanel("error"));

		Form<String> form = new Form<String>("searchForm", getModel());
		form.setOutputMarkupId(true);
		searchFormContainer.add(form);
		setForm(form);

		addOpenLink();

		AlertPanel<Void> ragAlert = new AlertPanel<Void>("ragAlert", AlertPanel.DANGER, getLabel("rag-not-available")) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return isSemantic() && !getRAGClient().isAvailable();
			}
		};
		ragAlert.setOutputMarkupPlaceholderTag(true);
		searchFormContainer.add(ragAlert);

		WebMarkupContainer effortContainer = new WebMarkupContainer("effortContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return isSemantic();
			}
		};
		effortContainer.setOutputMarkupPlaceholderTag(true);
		form.add(effortContainer);

		WebMarkupContainer tipoContainer = new WebMarkupContainer("tipoContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !isSemantic();
			}
		};
		tipoContainer.setOutputMarkupPlaceholderTag(true);
		form.add(tipoContainer);

		DropDownChoice<TipoDocumento> tipo = new DropDownChoice<TipoDocumento>("tipodocumento", new PropertyModel<TipoDocumento>(this, "tipoDocumento"), new LoadableDetachableModel<List<TipoDocumento>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<TipoDocumento> load() {
				return getCatalogService().getTiposDocumento();
			}
		}, new ChoiceRenderer<TipoDocumento>("label"));
		tipoContainer.add(tipo);
		addUpdatingBehavior(tipo);

		DropDownChoice<SearchType> type = new DropDownChoice<SearchType>("searchtype", new PropertyModel<SearchType>(this, "searchType"), Arrays.asList(SearchType.values()), new ChoiceRenderer<SearchType>("label"));
		form.add(type);
		type.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				// only these are refreshed, so the typed text is kept
				target.add(tipoContainer, effortContainer, ragAlert);
			}
		});

		DropDownChoice<DateRange> dates = new DropDownChoice<DateRange>("daterange", new PropertyModel<DateRange>(this, "dateRange"), Arrays.asList(DateRange.values()), new ChoiceRenderer<DateRange>("label"));
		form.add(dates);
		addUpdatingBehavior(dates);

		DropDownChoice<Materia> subject = new DropDownChoice<Materia>("subject", new PropertyModel<Materia>(this, "subjectOption"), new LoadableDetachableModel<List<Materia>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<Materia> load() {
				return getCatalogService().getMaterias();
			}
		}, new ChoiceRenderer<Materia>("label"));
		form.add(subject);
		addUpdatingBehavior(subject);

		// judge selector with the user's 5 most recent choices below it
		form.add(new DropdownSelectorWithHistory<Juez>("juez", new PropertyModel<Juez>(this, "juez"), new LoadableDetachableModel<List<Juez>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<Juez> load() {
				return getCatalogService().getJueces();
			}
		}, new LoadableDetachableModel<List<Juez>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<Juez> load() {
				return recentJueces();
			}
		}, "ApellidoNombre"));

		DropDownChoice<ReasoningEffortOption> effort = new DropDownChoice<ReasoningEffortOption>("reasoningeffort", new PropertyModel<ReasoningEffortOption>(this, "reasoningEffortOption"),
				Arrays.asList(ReasoningEffortOption.values()), new ChoiceRenderer<ReasoningEffortOption>("label"));
		effortContainer.add(effort);
		addUpdatingBehavior(effort);

		form.add(new TextAreaField<String>("text", new PropertyModel<String>(this, "text"), getLabel("text"), 9));

		SubmitButton<String> send = new SubmitButton<String>("send", getModel(), form) {
			private static final long serialVersionUID = 1L;

			@Override
			public void onSubmit(AjaxRequestTarget target) {
				GeneralSearchFormEditor.this.onSave(target);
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
		form.add(send);

		edit();

		form.updateModel();
		form.updateReload();
		form.visitChildren(Field.class, new IVisitor<Field<?>, Void>() {
			@Override
			public void component(Field<?> field, IVisit<Void> visit) {
				field.editOn();
			}
		});
	}

	/**
	 * Sets the selectors with the user's last selections, or with his preferences
	 * when there is no selection.
	 */
	private void loadUserValues() {
		try {
			Optional<User> ouser = getSessionUser();
			if (ouser.isEmpty())
				return;

			User user = ouser.get();
			Map<String, String> preferences = getUserPreferencesDBService().getByUser(user).map(UserPreferences::getPreferences).orElseGet(HashMap::new);
			UserSelectionsDBService selections = getUserSelectionsDBService();

			String type = selections.get(user, UserPreferences.SEARCH_TYPE, preferences.get(UserPreferences.SEARCH_TYPE));
			for (SearchType t : SearchType.values())
				if (t.name().equals(type))
					this.searchType = t;

			String range = selections.get(user, UserPreferences.DATE_RANGE, preferences.get(UserPreferences.DATE_RANGE));
			for (DateRange r : DateRange.values())
				if (r.getKey().equals(range))
					this.dateRange = r;

			String materiaId = selections.get(user, UserPreferences.MATERIA, preferences.get(UserPreferences.MATERIA));
			if (materiaId != null)
				setSubjectOption(getCatalogService().findMateria(materiaId));

			String juezId = selections.get(user, UserPreferences.JUEZ, preferences.get(UserPreferences.JUEZ));
			if (juezId != null)
				setJuez(getCatalogService().findJuez(juezId));

			String tipoId = selections.get(user, UserPreferences.TIPO, preferences.get(UserPreferences.TIPO));
			if (tipoId != null)
				setTipoDocumento(getCatalogService().findTipoDocumento(tipoId));

		} catch (Exception e) {
			logger.error(e);
		}
	}

	private void saveUserSelections() {
		try {
			Optional<User> ouser = getSessionUser();
			if (ouser.isEmpty())
				return;

			User user = ouser.get();
			UserSelectionsDBService selections = getUserSelectionsDBService();
			selections.set(user, UserPreferences.SEARCH_TYPE, getSearchType().name());
			selections.set(user, UserPreferences.DATE_RANGE, getDateRange().getKey());
			selections.set(user, UserPreferences.MATERIA, getSubjectOption().getId());
			selections.set(user, UserPreferences.JUEZ, getJuez().getId());
			selections.set(user, UserPreferences.TIPO, getTipoDocumento().getId());

		} catch (Exception e) {
			logger.error(e);
		}
	}

	private UserSelectionsDBService getUserSelectionsDBService() {
		return (UserSelectionsDBService) ServiceLocator.getInstance().getBean(UserSelectionsDBService.class);
	}

	private UserPreferencesDBService getUserPreferencesDBService() {
		return (UserPreferencesDBService) ServiceLocator.getInstance().getBean(UserPreferencesDBService.class);
	}

	/** link that expands / collapses the form, displayed once a search was executed */
	private void addOpenLink() {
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
				target.add(GeneralSearchFormEditor.this);
			}
		};
		openForm.add(new Label("openFormLabel", () -> formCollapsed ? "Abrir formulario de búsqueda" : "Cerrar formulario de búsqueda"));
		openContainer.add(openForm);
		add(openContainer);
	}

	private List<Juez> recentJueces() {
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

	/** Updates the model on every change, so the selection is never lost on submit. */
	private void addUpdatingBehavior(FormComponent<?> c) {
		c.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				// model already updated
			}
		});
	}

	/**
	 * Lexical {@link ApiSearch} for the current selections: filters text, fecha
	 * ("from TO *"), juez, voz and tipo; option type = lexical.
	 */
	public ApiSearch buildApiSearch() {

		Map<String, Object> filters = new LinkedHashMap<>();

		filters.put("text", getText().trim());

		DateRange dr = getDateRange();
		if (dr != null && dr != DateRange.ALL) {
			LocalDate from = dr.getFrom(ZoneId.systemDefault()).toLocalDate();
			filters.put("fecha", from + " TO *");
		}

		if (!getJuez().isTodos()) {
			List<String> ids = new ArrayList<>();
			ids.add(getJuez().getId());
			filters.put(Juez.ClassifierAlias, ids);
		}

		if (!getSubjectOption().isTodos()) {
			List<String> ids = new ArrayList<>();
			ids.add(getSubjectOption().getId());
			filters.put(Materia.ClassifierAlias, ids);
		}

		// "Todos" is restricted to the offered types (the server combines ids with OR)
		List<String> tipos = getTipoDocumento().isTodos() ? getCatalogService().getTipoDocumentoIds() : new ArrayList<>(List.of(getTipoDocumento().getId()));
		if (!tipos.isEmpty())
			filters.put(TipoDocumento.ClassifierAlias, tipos);

		ApiSearch search = new ApiSearch();
		search.setSite(SITE);
		search.setPage(0);
		search.setPageSize(25);
		search.setFacets(true);
		search.setSort("relevance");
		search.setFilters(filters);
		search.setOptions(new ApiSearchOptions()); // LEXICAL by default

		logger.debug("buildApiSearch -> " + filters);

		return search;
	}

	protected void onSave(AjaxRequestTarget target) {
		try {
			getForm().updateReload();

			if (getText() == null || getText().trim().isEmpty()) {
				searchFormContainer.addOrReplace(new SimpleAlertRow<String>("error", Model.of("Debe ingresar un texto para buscar")));
				target.add(this);
				return;
			}

			saveUserSelections();

			if (isSemantic())
				onSemanticSearch(target);
			else
				onTextualSearch(buildApiSearch(), target);

		} catch (Exception e) {
			logger.error(e);
			searchFormContainer.addOrReplace(new SimpleAlertRow<Void>("error", e));
		}
		target.add(this);
	}

	/** fires the {@link SearchEvent} and collapses the form */
	protected void onSemanticSearch(AjaxRequestTarget target) {
		fireScanAll(new SearchEvent(getText(), getDateRange(), getSubjectOption(), getJuez(), getReasoningEffortOption(), target));
		setFormCollapsed(true);
	}

	protected void onTextualSearch(ApiSearch search, AjaxRequestTarget target) {
		setResponsePage(new SearchPage(search));
	}
}
