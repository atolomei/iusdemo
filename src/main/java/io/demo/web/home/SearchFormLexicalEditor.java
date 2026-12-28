package io.demo.web.home;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.util.visit.IVisit;
import org.apache.wicket.util.visit.IVisitor;

import io.demo.Logger;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.results.DateRange;
import io.demo.service.JudicialCatalogService;
import io.demo.service.JuezHistoryService;
import io.demo.service.ServiceLocator;
import io.demo.web.component.DropdownSelectorWithHistory;
import io.demo.web.search.SearchPage;
import io.wktui.error.SimpleAlertRow;
import io.wktui.form.Form;
import io.wktui.form.button.SubmitButton;
import io.wktui.form.field.Field;
import io.wktui.form.field.TextAreaField;
import kbee.api.model.ApiSearch;
import wktui.base.InvisiblePanel;

/**
 * Form of the lexical search: Período / Materia / Juez / Consulta. On submit it
 * builds an {@link ApiSearch} and opens the {@link SearchPage}, which executes it
 * against the KBEE server.
 */
public class SearchFormLexicalEditor extends ObjectEditor<String> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(SearchFormLexicalEditor.class.getName());

	public static final String SITE = "pjsf";

	private TextAreaField<String> textField;
	private WebMarkupContainer searchFormContainer;
	private String text;

	private DateRange dateRange = DateRange.getDefault();
	private Materia subjectOption = Materia.getDefault();
	private Juez juez = Juez.getDefault();

	public SearchFormLexicalEditor(String id) {
		this(id, Model.of(new String()));
	}

	public SearchFormLexicalEditor(String id, IModel<String> model) {
		super(id, model);
		this.setOutputMarkupId(true);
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

	public String getText() {
		return text;
	}

	public void setText(String text) {
		this.text = text;
	}

	protected JudicialCatalogService getCatalogService() {
		return (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		this.searchFormContainer = new WebMarkupContainer("searchFormContainer");
		this.searchFormContainer.setOutputMarkupPlaceholderTag(true);
		add(this.searchFormContainer);

		searchFormContainer.add(new InvisiblePanel("error"));

		Form<String> form = new Form<String>("searchForm", getModel());
		form.setOutputMarkupId(true);
		searchFormContainer.add(form);
		setForm(form);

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

		textField = new TextAreaField<String>("text", new PropertyModel<String>(this, "text"), getLabel("text"), 9);
		getForm().add(textField);

		SubmitButton<String> sm = new SubmitButton<String>("send", getModel(), getForm()) {

			private static final long serialVersionUID = 1L;

			@Override
			public void onSubmit(AjaxRequestTarget target) {
				SearchFormLexicalEditor.this.onSave(target);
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
	 * Builds the {@link ApiSearch} for the current selections:
	 * <ul>
	 * <li>text -> filters["text"]</li>
	 * <li>Período -> filters["fecha"] = "from TO *"</li>
	 * <li>Juez -> filters["juez"] = [id]</li>
	 * <li>Materia -> filters["voz"] = [id]</li>
	 * </ul>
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

		ApiSearch search = new ApiSearch();
		search.setSite(SITE);
		search.setPage(0);
		search.setPageSize(25);
		search.setFacets(true);
		search.setSort("relevance");
		search.setFilters(filters);
		
		logger.debug("buildApiSearch -> " + search.toString());
		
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

			setResponsePage(new SearchPage(buildApiSearch()));

		} catch (Exception e) {
			logger.error(e);
			searchFormContainer.addOrReplace(new SimpleAlertRow<Void>("error", e));
			target.add(this);
		}
	}
}
