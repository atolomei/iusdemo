package io.demo.web.search;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.event.IEvent;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.pages.RedirectPage;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.servlet.ServletWebRequest;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.Logger;
import io.demo.model.RAGDocumento;
import io.demo.model.User;
import io.demo.model.db.service.ServerConfigurationDBService;
import io.demo.search.lexical.LexicalDocumento;
import io.demo.search.ui.SearchContext;
import io.demo.service.LogVisitService;
import io.demo.service.ServiceLocator;
import io.demo.service.Settings;
import io.demo.web.WebSessionUser;
import io.demo.web.detail.DemoFalloPage;
import io.demo.web.detail.FalloResults;
import io.demo.web.panel.DemoObjectListItemPanel;
import io.wktui.error.AlertPanel;
import io.wktui.event.SimpleAjaxWicketEvent;
import io.wktui.struct.list.ListPanelMode;
import io.wktui.struct.list.PagedDataSource;
import io.wktui.struct.list.PagedListPanel;
import wktui.base.BasePanel;

/**
 * List browser: toolbar ({@link SearchListBrowserToolbar}) and a
 * {@link PagedListPanel} with the results of the lexical search (simulated
 * content if the page was not opened with a lexical search).
 * <p>
 * The toolbar fires events that the {@link SearchPage} listens and forwards to
 * the on* methods of this panel.
 * </p>
 */
public class SearchResultsListBrowser extends BasePanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(SearchResultsListBrowser.class.getName());

	private final SearchContext context;
	private final SearchListState state = new SearchListState();

	private PagedListPanel<RAGDocumento> list;
	private SearchListBrowserToolbar toolbar;
	private int filtersRevision = 0;

	public SearchResultsListBrowser(String id, SearchContext context) {
		super(id);
		this.context = context;
	}

	public SearchListState getState() {
		return state;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		if (context.isLexical()) {
			// the server sorts by date only in descending order
			state.setOrders(List.of(SearchOrder.RELEVANCE, SearchOrder.DATE_DESC, SearchOrder.TITLE));
			context.prepareLexical(0, state.getPageSize(), LexicalSearchSource.toSort(state.getOrder()));
		}

		add(new AlertPanel<Void>("error", AlertPanel.DANGER, Model.of("No se pudo ejecutar la búsqueda en el servidor. Intente nuevamente.")) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return context.isLexicalError();
			}
		});

		toolbar = new SearchListBrowserToolbar("toolbar", Model.of(state));
		add(toolbar);

		PagedDataSource<RAGDocumento> source = context.isLexical() ? new LexicalSearchSource(context, state) : new SimulatedSearchSource(state);

		list = new PagedListPanel<RAGDocumento>("hits", source) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !context.isLexicalError();
			}

			@Override
			protected WebMarkupContainer getListItemExpandedPanel(IModel<RAGDocumento> model, ListPanelMode mode) {
				if (model.getObject() instanceof LexicalDocumento d)
					return new LexicalSearchItemExpandedPanel("expanded-panel", Model.of(d));
				return super.getListItemExpandedPanel(model, mode);
			}

			@Override
			protected Panel getListItemPanel(IModel<RAGDocumento> model, ListPanelMode mode) {
				return new DemoObjectListItemPanel<RAGDocumento>("row-element", model, mode) {
					private static final long serialVersionUID = 1L;

					@Override
					public IModel<String> getInfo() {
						if (getModel().getObject() instanceof LexicalDocumento d)
							return Model.of(d.getResumen() != null ? d.getResumen() : "");
						return Model.of("Texto simulado del documento " + getModel().getObject().getId() + ".");
					}

					@Override
					public void onClick() {
						if (context.isLexical())
							openDocument(getModel().getObject());
						else
							context.select(getModel().getObject().getId());
					}
				};
			}
		};
		list.setBorder(false);
		list.setHasExpander(context.isLexical());
		list.setHasNavigation(false);
		
		list.setPageSize(state.getPageSize());
		list.setListPanelMode(toListMode(state.getViewMode()));
		add(list);
	}

	@Override
	protected void onBeforeRender() {
		if (context.isLexical()) {
			if (filtersRevision != context.getFiltersRevision()) {
				filtersRevision = context.getFiltersRevision();
				list.refresh(null, true);
			}
			// executed before the children, which depend on the result
			context.prepareLexical((int) list.getCurrentPage(), state.getPageSize(), LexicalSearchSource.toSort(state.getOrder()));
			context.getResponse();
		}
		syncState();
		super.onBeforeRender();
	}

	@Override
	public void onDetach() {
		super.onDetach();
		// a failed search is not kept, the next request retries
		if (context.isLexicalError())
			context.invalidate();
	}

	/** opens the sentencia, or its page in the external site if so configured */
	private void openDocument(RAGDocumento doc) {

		String id = doc.getPjsfDocumentId();
		if (id == null) {
			logger.error("documentId is null for " + doc.getTitle());
			return;
		}

		Optional<User> user = WebSessionUser.get();
		ServerConfigurationDBService config = (ServerConfigurationDBService) ServiceLocator.getInstance().getBean(ServerConfigurationDBService.class);

		if (config.isUseExternalUrl(user.orElse(null))) {
			logVisit(user, id);
			Settings settings = (Settings) ServiceLocator.getInstance().getBean(Settings.class);
			setResponsePage(new RedirectPage(settings.getBasePJSFUrl() + id));
			return;
		}

		
		// ----
		
		// TODO VER AT
		//
		List<IModel<RAGDocumento>> items = new ArrayList<>();
		for (LexicalDocumento d : context.getLexicalResponse().getDocuments())
			items.add(Model.of((RAGDocumento) d));
		FalloResults.set(items, null);

		PageParameters params = new PageParameters();
		params.add("id", id);
		setResponsePage(new DemoFalloPage(params));
	}

	private void logVisit(Optional<User> user, String id) {
		if (user.isEmpty())
			return;
		try {
			LogVisitService service = (LogVisitService) ServiceLocator.getInstance().getBean(LogVisitService.class);
			String userAgent = ((ServletWebRequest) getRequest()).getContainerRequest().getHeader("User-Agent");
			service.logDocumentView(user.get().getId(), getSession().getId(), userAgent, id);
		} catch (Exception e) {
			logger.error(e);
		}
	}

	private static ListPanelMode toListMode(SearchListViewMode m) {
		return m == SearchListViewMode.EXPANDED ? ListPanelMode.TITLE_TEXT : ListPanelMode.TITLE;
	}

	/** copies the position inside the result set to the state read by the toolbar */
	private void syncState() {
		if (list == null)
			return;
		state.setPage(list.getCurrentPage());
		state.setTotal(list.isTotalKnown() ? list.getTotal() : -1);
	}

	private void refreshToolbar(AjaxRequestTarget target) {
		syncState();
		// lexical: the whole panel, the search may fail and show the alert
		target.add(context.isLexical() ? this : toolbar);
	}

	// --- actions requested by the page ------------------------------------

	public void onOrderChanged(SearchOrder order, AjaxRequestTarget target) {
		state.setOrder(order);
		list.refresh(target, true);
		refreshToolbar(target);
	}

	public void onViewModeChanged(SearchListViewMode mode, AjaxRequestTarget target) {
		state.setViewMode(mode);
		list.setListPanelMode(toListMode(mode));
		list.refresh(target, false);
		refreshToolbar(target);
	}

	public void onPageSizeChanged(int pageSize, AjaxRequestTarget target) {
		state.setPageSize(Integer.valueOf(pageSize));
		list.setPageSize(pageSize);
		list.refresh(target, true);
		refreshToolbar(target);
	}

	public void onNavigate(SearchListEvents.NavigationEvent.Direction direction, AjaxRequestTarget target) {
		long p = list.getCurrentPage() + (direction == SearchListEvents.NavigationEvent.Direction.NEXT ? 1 : -1);
		list.setCurrentPage(p);
		list.refresh(target, false);
		refreshToolbar(target);
	}

	/** the page navigator of the list was used */
	@Override
	public void onEvent(IEvent<?> event) {
		super.onEvent(event);
		if (event.getPayload() instanceof SimpleAjaxWicketEvent) {
			SimpleAjaxWicketEvent e = (SimpleAjaxWicketEvent) event.getPayload();
			if (PagedListPanel.PAGE_CHANGED.equals(e.getName()) && e.getTarget() != null) {
				refreshToolbar(e.getTarget());
			}
		}
	}
}
