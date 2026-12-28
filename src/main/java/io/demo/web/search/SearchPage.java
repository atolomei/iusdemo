package io.demo.web.search;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import io.wktui.event.SimpleAjaxWicketEvent;
import io.wktui.event.UIEvent;
import io.wktui.event.WicketEventListener;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.model.catalog.TipoDocumento;
import io.demo.results.DateRange;
import io.demo.service.JudicialCatalogService;
import io.demo.service.ServiceLocator;
import io.demo.web.home.DemoHomePage;
import io.demo.web.home.GeneralSearchFormEditor;
import wktui.base.InvisiblePanel;
import kbee.api.model.ApiSearch;
import io.demo.model.User;
import io.demo.web.discussion.post.DiscussionLayoutToolbarItem;
import io.demo.search.ui.SearchContext;
import io.demo.web.page.BasePage;
import io.demo.web.page.DemoBasePage;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.toolbar.BreadcrumbToolbarItem;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;

import io.wktui.nav.breadcrumb.BCElement;

/**
 * Search page: initial query form, list browser with the results returned by
 * the server (paginated) and a filters panel with the facets of the result set.
 * <p>
 * It only talks to the DM layer through {@link SearchContext}.
 * </p>
 */
@MountPath("/search")
@AuthorizeInstantiation({ "ROLE_USER" })
public class SearchPage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(SearchPage.class.getName());

	private final SearchContext context = new SearchContext();

	private WebMarkupContainer mainContainer;
	private WebMarkupContainer filtersContainer;
	private WebMarkupContainer resultsContainer;
	private SearchResultsListBrowser results;
	private DiscussionLayoutToolbarItem layoutItem;
	private SearchFormToggleToolbarItem searchItem;
	private WebMarkupContainer generalSearchContainer;
	/** created the first time it is displayed */
	private GeneralSearchFormEditor generalSearch;
	private boolean searchFormVisible = false;

	public SearchPage(PageParameters parameters) {
		super(parameters);
		if (!parameters.get("q").isEmpty())
			context.newSearch(parameters.get("q").toString());
	}

	/**
	 * Lexical search: the {@link ApiSearch} is executed against the KBEE server.
	 */
	public SearchPage(ApiSearch apiSearch) {
		this(new PageParameters());
		context.newLexicalSearch(apiSearch);
	}

	protected void fillBreadCrumb(BreadCrumb<Void> bc) {
		bc.addElement(new BCElement(getLabel("results")));
	}

	/** items shown on the right of the header (may be empty) */
	protected List<ToolbarItem> getHeaderRightItems() {
		List<ToolbarItem> items = new ArrayList<ToolbarItem>();
		searchItem = new SearchFormToggleToolbarItem("item", () -> searchFormVisible) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onCick(AjaxRequestTarget target) {
				SearchPage.this.onSearchFormToggle(target);
			}
		};
		items.add(searchItem);
		layoutItem = new DiscussionLayoutToolbarItem("item", () -> results != null && results.getState().isOnePanel()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onCick(AjaxRequestTarget target) {
				SearchPage.this.onLayoutToggle(target);
			}
		};
		items.add(layoutItem);
		return items;
	}

	/** toggles one panel / two panels layout */
	protected void onLayoutToggle(AjaxRequestTarget target) {
		results.getState().setOnePanel(!results.getState().isOnePanel());
		layoutItem.refresh(target);
		target.add(mainContainer);
	}

	/** shows / hides the general search form */
	protected void onSearchFormToggle(AjaxRequestTarget target) {
		if (searchFormVisible) {
			searchFormVisible = false;
			searchItem.refresh(target);
			target.add(generalSearchContainer);
		} else
			showSearchForm(target);
	}

	private void showSearchForm(AjaxRequestTarget target) {
		if (generalSearch == null) {
			generalSearch = newGeneralSearchForm("generalSearch");
			generalSearchContainer.addOrReplace(generalSearch);
		}
		searchFormVisible = true;
		searchItem.refresh(target);
		target.add(generalSearchContainer);
	}

	/** form prefilled with the current search */
	private GeneralSearchFormEditor newGeneralSearchForm(String id) {

		GeneralSearchFormEditor form = new GeneralSearchFormEditor(id) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSemanticSearch(AjaxRequestTarget target) {
				// the semantic results are displayed by the home page
				PageParameters params = new PageParameters();
				params.add("query", getText());
				params.add("dateRange", getDateRange().getKey());
				if (!getSubjectOption().isTodos())
					params.add("subjectId", getSubjectOption().getId());
				if (!getJuez().isTodos())
					params.add("juezId", getJuez().getId());
				params.add("reasoningEffortOption", getReasoningEffortOption().ordinal());
				SearchPage.this.setResponsePage(new DemoHomePage(params));
			}
		};

		if (!context.isLexical()) {
			form.setText(context.getQuery().getText());
			return form;
		}

		Map<String, Object> filters = context.getFormFilters();
		form.setSearchType(GeneralSearchFormEditor.SearchType.TEXTUAL);
		form.setText((String) filters.get("text"));

		DateRange dateRange = DateRange.ALL;
		if (filters.get("fecha") instanceof String fecha) {
			LocalDate from = LocalDate.parse(fecha.substring(0, 10));
			dateRange = DateRange.estimate(from.atStartOfDay(ZoneId.systemDefault()).toOffsetDateTime(), (OffsetDateTime) null);
		}
		form.setDateRange(dateRange);

		JudicialCatalogService catalog = (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
		if (filters.get(Juez.ClassifierAlias) instanceof List<?> ids && ids.size() == 1)
			form.setJuez(catalog.findJuez(String.valueOf(ids.get(0))));
		if (filters.get(Materia.ClassifierAlias) instanceof List<?> ids && ids.size() == 1)
			form.setSubjectOption(catalog.findMateria(String.valueOf(ids.get(0))));
		// several ids means "Todos", the default
		if (filters.get(TipoDocumento.ClassifierAlias) instanceof List<?> ids && ids.size() == 1)
			form.setTipoDocumento(catalog.findTipoDocumento(String.valueOf(ids.get(0))));
		return form;
	}

	@Override
	protected Panel createHeaderPanel() {
		try {
			List<ToolbarItem> items = new ArrayList<ToolbarItem>();

			BreadCrumb<Void> bc = createBreadCrumb();
			fillBreadCrumb(bc);
			BreadcrumbToolbarItem bci = new BreadcrumbToolbarItem("item", bc);
			bci.setAlign(Align.TOP_LEFT);
			items.add(bci);

			for (ToolbarItem t : getHeaderRightItems()) {
				t.setAlign(Align.TOP_RIGHT);
				items.add(t);
			}

			return new Toolbar("page-header", items) {
				private static final long serialVersionUID = 1L;

				@Override
				public void onInitialize() {
					super.onInitialize();
					setOutputMarkupId(true);
				}
			};

		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		// if (!getServerConfiguration().getDiscussionGroupsEnabled() ) {
		// return (isRoot(ouser)) || isAdmin(ouser);
		// }

		return ouser.get().getRole() != null;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		generalSearchContainer = new WebMarkupContainer("generalSearchContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return searchFormVisible;
			}
		};
		generalSearchContainer.setOutputMarkupPlaceholderTag(true);
		generalSearchContainer.add(new InvisiblePanel("generalSearch"));
		add(generalSearchContainer);

		mainContainer = new WebMarkupContainer("mainContainer");
		mainContainer.setOutputMarkupId(true);
		add(mainContainer);

		filtersContainer = new WebMarkupContainer("filtersContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !results.getState().isOnePanel();
			}
		};
		mainContainer.add(filtersContainer);
		filtersContainer.add(new FiltersPanel("filters", context));

		resultsContainer = new WebMarkupContainer("resultsContainer");
		resultsContainer.add(AttributeModifier.replace("class", () -> results.getState().isOnePanel() ? "contentPanel col-md-12" : "contentPanel col-md-6 col-lg-7 col-xl-8 col-xxl-9"));
		mainContainer.add(resultsContainer);

		results = new SearchResultsListBrowser("results", context);
		resultsContainer.add(results);
	}

	/**
	 * handles the toolbar / dropdown events; the actual process is delegated to the
	 * list browser
	 */
	@Override
	protected void addListeners() {

		listen(SearchListEvents.OrderEvent.class, e -> results.onOrderChanged(e.getOrder(), e.getTarget()));
		listen(SearchListEvents.ViewModeEvent.class, e -> results.onViewModeChanged(e.getViewMode(), e.getTarget()));
		listen(SearchListEvents.PageSizeEvent.class, e -> results.onPageSizeChanged(e.getPageSize(), e.getTarget()));
		listen(SearchListEvents.NavigationEvent.class, e -> results.onNavigate(e.getDirection(), e.getTarget()));
		listen(SearchListEvents.FiltersEvent.class, e -> {
			// the form is only opened by the user; if closed, it is recreated the
			// next time with the current filters
			if (!searchFormVisible)
				generalSearch = null;
			e.getTarget().add(mainContainer);
		});
		listen(SearchListEvents.LayoutEvent.class, e -> {
			results.getState().setOnePanel(!results.getState().isOnePanel());
			e.getTarget().add(mainContainer);
		});
	}

	private interface Handler<E> extends Serializable {
		void handle(E event);
	}

	private <E extends SimpleAjaxWicketEvent> void listen(Class<E> type, Handler<E> handler) {
		add(new WicketEventListener<E>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(E event) {
				logger.debug(event.toString());
				handler.handle(event);
			}

			@Override
			public boolean handle(UIEvent event) {
				return type.isInstance(event);
			}
		});
	}
}
