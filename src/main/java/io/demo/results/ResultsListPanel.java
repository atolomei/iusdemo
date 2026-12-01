package io.demo.results;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.pages.RedirectPage;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.servlet.ServletWebRequest;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.Logger;
import io.demo.model.Query;
import io.demo.model.RAGDocumento;
import io.demo.model.User;
import io.demo.service.LogVisitService;
import io.demo.service.ServiceLocator;
import io.demo.service.Settings;
import io.demo.service.TestQueriesService;
import io.demo.web.detail.DemoFalloPage;
import io.demo.web.detail.FalloResults;
import io.demo.web.home.AnalysisPanel;
import io.demo.web.panel.DemoObjectListItemPanel;
import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;
import jakarta.servlet.http.HttpServletRequest;

/**
 * List of results: title and subtitle with a link to the document.
 * <p>
 * Used by {@link ResultsPanel} (expandable, with the analysis panel) and by the
 * toolbar of {@link DemoFalloPage} (fixed list, not expandable).
 * </p>
 */
public class ResultsListPanel<T extends RAGDocumento> extends ListPanel<T> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(ResultsListPanel.class.getName());

	private List<IModel<T>> items;
	private IModel<Query> queryModel;
	private boolean expandable;

	public ResultsListPanel(String id, IModel<Query> queryModel, boolean expandable) {
		this(id, null, queryModel, expandable);
	}

	public ResultsListPanel(String id, List<IModel<T>> items, IModel<Query> queryModel, boolean expandable) {
		super(id);
		this.items = items;
		this.queryModel = queryModel;
		this.expandable = expandable;

		setBorder(false);
		setHasExpander(expandable);
		setSettings(false);
		setToolbarVisible(false);
		setListPanelMode(expandable ? ListPanelMode.TITLE_TEXT : ListPanelMode.TITLE);
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (items != null)
			items.forEach(i -> i.detach());
		if (queryModel != null)
			queryModel.detach();
	}

	public boolean isExpandable() {
		return expandable;
	}

	public String getToolbarCss() {
		return " w-100 border rounded float-start pt-2 pb-2 ps-3 pe-3 mb-2";
	}

	@Override
	public List<IModel<T>> getItems() {
		return (items != null) ? items : new ArrayList<IModel<T>>();
	}

	@Override
	public Integer getTotalItems() {
		return Integer.valueOf(getItems().size());
	}

	@Override
	protected Panel getListItemExpandedPanel(IModel<T> model, ListPanelMode mode) {
		return getObjectListItemExpandedPanel(model, mode);
	}

	protected Panel getObjectListItemExpandedPanel(IModel<T> model, ListPanelMode mode) {
		if (!expandable)
			return null;
		return new AnalysisPanel<T>("expanded-panel", model, queryModel);
	}

	@Override
	protected Panel getListItemPanel(IModel<T> model, ListPanelMode mode) {

		return new DemoObjectListItemPanel<T>("row-element", model, mode) {

			private static final long serialVersionUID = 1L;

			@Override
			public WebMarkupContainer getObjectMenu() {
				return ResultsListPanel.this.getObjectMenu(getModel());
			}

			@Override
			public void onClick() {
				ResultsListPanel.this.onItemClick(getModel());
			}

			@Override
			public IModel<String> getInfo() {
				return ResultsListPanel.this.getObjectInfo(getModel());
			}

			@Override
			public IModel<String> getObjectTitle() {
				return ResultsListPanel.this.getObjectTitle(getModel());
			}

			@Override
			public String getTitleIcon() {
				return ResultsListPanel.this.getObjectTitleIcon(getModel());
			}

			@Override
			protected IModel<String> getObjectSubtitle() {
				return ResultsListPanel.this.getObjectSubtitle(getModel());
			}

			@Override
			public String getImageSrc() {
				return ResultsListPanel.this.getObjectImageSrc(getModel());
			}
		};
	}

	protected void onItemClick(IModel<T> model) {
		openItem(model);
	}

	/**
	 * Opens the document: external source, or the {@link DemoFalloPage}. The list
	 * is saved in the session so the page toolbar can show it.
	 */
	public void openItem(IModel<T> model) {

		
		if (getConfigService().isUseExternalUrl(io.demo.web.WebSessionUser.get().orElse(null))) {
			
			String base = getSettingsService().getBasePJSFUrl();
			if (model.getObject().getPjsfDocumentId() != null) {
				try {
					Optional<User> ou = io.demo.web.WebSessionUser.get();
					
					if (!ou.isEmpty()) {
					
						LogVisitService logVisitService = (LogVisitService) ServiceLocator.getInstance().getBean(LogVisitService.class);
						org.apache.wicket.Session session = getSession();
						ServletWebRequest servletRequest = (ServletWebRequest) RequestCycle.get().getRequest();
						HttpServletRequest request = (HttpServletRequest) servletRequest.getContainerRequest();
						String userAgent = request.getHeader("User-Agent");
						logVisitService.logDocumentView(  ou.get().getId(), 
												(session != null ? session.getId() : null),
												userAgent, 
												model.getObject().getPjsfDocumentId());
						
					}
				} catch (Exception e) {
					logger.error(e);

				}
				setResponsePage(new RedirectPage(base + model.getObject().getPjsfDocumentId()));
			} else {
				logger.error("dcumentId is null for " + model.getObject().getTitle());
			}
		} else {
			FalloResults.set(getItems(), queryModel);
			PageParameters params = new PageParameters();
			params.add("id", model.getObject().getPjsfDocumentId());
			setResponsePage(new DemoFalloPage(params));
		}
	}

	protected boolean isShowQueryLevel() {
		return true;
	}

	protected String getObjectTitleIcon(IModel<T> model) {
		return null;
	}

	protected IModel<String> getObjectTitle(IModel<T> model) {

		String title = model.getObject().getTitle();
		//String id = model.getObject().getPjsfDocumentId();

/**
		if (id != null && queryModel != null && queryModel.getObject() != null) {
			boolean b = getTestQueriesService().check(queryModel.getObject().getQuery(), id);
			return Model.of(title + (b ? " <span class=\"badge bg-warning\">#</span>" : ""));
		}
		**/
		return new Model<String>(title);
	}

	protected IModel<String> getObjectSubtitle(IModel<T> model) {

		StringBuilder sb = new StringBuilder();

		String s = model.getObject().getSubtitle();
		sb.append(s);

		if (model.getObject().getStance() != null)
			sb.append("<br/>" + model.getObject().getStance().getLabel());

		if (isShowQueryLevel()) {
			QueryLevelOption o = QueryLevelOption.of(model.getObject().getQueryLevel());
			if (o != null)
				sb.append("<br/>" + o.getLabel() + "");
		}

		return Model.of(sb.toString());
	}

	protected IModel<String> getObjectInfo(IModel<T> model) {
		return null;
	}

	protected WebMarkupContainer getObjectMenu(IModel<T> model) {
		return null;
	}

	protected String getObjectImageSrc(IModel<T> model) {
		return null;
	}

	protected io.demo.model.db.service.ServerConfigurationDBService getConfigService() {
		return (io.demo.model.db.service.ServerConfigurationDBService) ServiceLocator.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class);
	}

	protected Settings getSettingsService() {
		return (Settings) ServiceLocator.getInstance().getBean(Settings.class);
	}

	protected TestQueriesService getTestQueriesService() {
		return (TestQueriesService) ServiceLocator.getInstance().getBean(TestQueriesService.class);
	}
}
