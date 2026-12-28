package io.demo.web.reports;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.model.Icons;
import io.demo.model.Role;
import io.demo.model.Stat;
import io.demo.model.User;
import io.demo.web.page.DemoObjectPage;
import io.wktui.error.ErrorPanel;
import io.wktui.event.MenuAjaxEvent;
import io.wktui.event.UIEvent;
import io.wktui.nav.breadcrumb.BCElement;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import wktui.base.INamedTab;
import wktui.base.NamedTab;

/**
 * Reports. Each report is an internal panel, selected with the dropdown menu
 * of the toolbar or with the "tab" page parameter, e.g. /reports?tab=queries
 * 
 * Uses the markup of {@link DemoObjectPage}. The page has no object.
 */
@org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation({ io.demo.model.Role.ROLE_ADMIN })
@MountPath("/reports")
public class ReportsPage extends DemoObjectPage<User> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(ReportsPage.class.getName());

	public static final String TAB_USAGE = "usage";
	public static final String TAB_USAGE_USERS = "usage-users";
	public static final String TAB_USER_ACTIVITY = "user-activity";
	public static final String TAB_VISITS = "visits";
	public static final String TAB_QUERIES = "queries";
	public static final String TAB_FEEDBACK = "queryfeedback";

	public static final String TAB_TOKENS = "tokens";

	private static final String[] TABS = { TAB_USAGE, TAB_USAGE_USERS, TAB_USER_ACTIVITY, TAB_VISITS, TAB_QUERIES, TAB_FEEDBACK, TAB_TOKENS };

	public ReportsPage() {
		this(new PageParameters());
	}

	public ReportsPage(PageParameters parameters) {
		super(parameters);
	}

	@Override
	protected boolean isObjectRequired() {
		return false;
	}

	@Override
	protected Optional<User> getObject(Long id) {
		return Optional.empty();
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {
		if (ouser.isEmpty())
			return false;
		Role role = ouser.get().getRole();
		return role == Role.SYSADMIN || role == Role.ADMIN;
	}

	@Override
	protected List<INamedTab> getInternalPanels() {

		List<INamedTab> tabs = new ArrayList<INamedTab>();

		for (String name : TABS) {
			tabs.add(new NamedTab(getLabel(name), name) {
				private static final long serialVersionUID = 1L;

				@Override
				public WebMarkupContainer getPanel(String panelId) {
					return createReportPanel(panelId, getName());
				}
			});
		}

		if (getStartTab() == null)
			setStartTab(TAB_USAGE);

		return tabs;
	}

	/** a new panel each time, so the report is reloaded when it is selected */
	protected WebMarkupContainer createReportPanel(String panelId, String name) {
		switch (name) {
		case TAB_USAGE_USERS:
			return new UsageByUserReportPanel(panelId);
		case TAB_USER_ACTIVITY:
			return new UserActivityReportPanel(panelId);
		case TAB_VISITS:
			return new UsersVisitsReportPanel(panelId);
		case TAB_QUERIES:
			return new QueryLogReportPanel(panelId);
		case TAB_FEEDBACK:
			return new QueryFeedbackReportPanel(panelId);
		case TAB_TOKENS:
			return new TokenUsageReportPanel(panelId);
		case TAB_USAGE:
		default:
			return new UsageGlobalReportPanel(panelId);
		}
	}

	@Override
	protected List<ToolbarItem> getToolbarItems() {
		List<ToolbarItem> items = new ArrayList<ToolbarItem>();
		items.add(new ReportsNavDropDownMenuToolbarItem("item", getLabel("reports"), Align.TOP_RIGHT));
		return items;
	}

	@Override
	public void togglePanel(int index, AjaxRequestTarget target) {
		super.togglePanel(index, target);
		// the title of the header is the title of the current report
		Component header = get("page-header");
		if (header != null && header.getOutputMarkupId())
			target.add(header);
	}

	@Override
	protected void addListeners() {

		add(new io.wktui.event.WicketEventListener<MenuAjaxEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(MenuAjaxEvent event) {
				logger.debug(event.toString());
				for (String name : TABS) {
					if (name.equals(event.getName())) {
						ReportsPage.this.togglePanel(name, event.getTarget());
						return;
					}
				}
			}

			@Override
			public boolean handle(UIEvent event) {
				return event instanceof MenuAjaxEvent;
			}
		});
	}

	/** title of the report currently shown */
	private IModel<String> getCurrentTitleModel() {
		return new IModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				String name = getCurrentTabName();
				if (name == null)
					name = getStartTab() != null ? getStartTab() : TAB_USAGE;
				return getString(name, null, name);
			}
		};
	}

	@Override
	protected Panel createHeaderPanel() {
		try {
			BreadCrumb<Void> bc = createBreadCrumb();
			bc.addElement(new BCElement(getLabel("reports")));
			//bc.addElement(new BCElement(getCurrentTitleModel()));

			io.demo.web.panel.JumboPageHeaderPanel<Void> ph = new io.demo.web.panel.JumboPageHeaderPanel<Void>("page-header", null, getCurrentTitleModel());
			ph.setContext(getLabel("reports"));
			ph.setBreadCrumb(bc);
			ph.setIcon(Icons.Report);
			ph.setHeaderCss("mb-0 pb-2 border-none");
			ph.setOutputMarkupId(true);
			return ph;

		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
	}
}
