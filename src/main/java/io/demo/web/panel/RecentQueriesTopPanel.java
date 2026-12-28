package io.demo.web.panel;

import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.Logger;
import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.results.DateRange;
import io.demo.service.RecentQueriesService;
import io.demo.service.ServiceLocator;
import io.demo.service.UserSettingsService;
import io.demo.web.home.DemoHomePage;
import wktui.base.InvisiblePanel;
import wktui.base.ModelPanel;

/**
 * Drop-down of the global top panel with the "Consultas recientes" (bookmark
 * icon). The content is loaded lazily: nothing is rendered or queried until the
 * user clicks the icon, and it is reloaded every time the drop-down is opened.
 */
public class RecentQueriesTopPanel extends ModelPanel<User> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(RecentQueriesTopPanel.class.getName());

	/** light view of a recent query, safe to keep in the session */
	private record ServerQueryItem(String id, String question, String user, String date, String range, String result) implements java.io.Serializable {
	}

	private WebMarkupContainer content;

	/** true once the user opened the drop-down */
	private boolean loaded = false;

	/** true -> "Mis consultas" tab, false -> "Todas" tab */
	private boolean mineTab = true;

	private List<ServerQueryItem> items = new ArrayList<>();

	public RecentQueriesTopPanel(String id, IModel<User> model) {
		super(id, model);
		setOutputMarkupId(true);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		mineTab = !(isRoot() || isAdmin());

		// toggle: Bootstrap opens the menu, the ajax call (re)loads the content
		AjaxLink<Void> toggle = new AjaxLink<Void>("toggle") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				loaded = true;
				loadItems();
				target.add(content);
			}
		};
		add(toggle);

		content = new WebMarkupContainer("content") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return loaded;
			}
		};
		content.setOutputMarkupPlaceholderTag(true);
		add(content);

		if (isRoot() || isAdmin())
			content.add(newTab("tabAll", false));
		else
			content.add(new InvisiblePanel("tabAll"));

		content.add(newTab("tabMine", true));

		content.add(new Label("empty", "No hay consultas recientes") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return items.isEmpty();
			}
		});

		content.add(new ListView<ServerQueryItem>("items", (IModel<List<ServerQueryItem>>) () -> items) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<ServerQueryItem> item) {
				final ServerQueryItem q = item.getModelObject();
				Link<Void> link = new Link<Void>("itemLink") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						onSearch(q.id(), q.question());
					}
				};
				link.add(new AttributeModifier("class", "title-link"));
				link.add(new Label("itemText", q.question()));
				item.add(link);
				item.add(new Label("itemInfo", q.date() + (q.range() != null ? " - " + q.range() : "") + (q.user() != null ? " - " + q.user() : "") + (q.result() != null && !"SUCCESS".equals(q.result()) ? " - " + q.result() : "")));
			}
		});
	}

	private AjaxLink<Void> newTab(String id, final boolean mine) {
		AjaxLink<Void> tab = new AjaxLink<Void>(id) {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				mineTab = mine;
				loadItems();
				target.add(content);
			}
		};
		tab.add(AttributeAppender.append("class", (IModel<String>) () -> (mineTab == mine) ? "active" : ""));
		return tab;
	}

	/**
	 * loads the recent queries of the selected tab from the local cache (no RAG
	 * call)
	 */
	private void loadItems() {

		int max = ((UserSettingsService) ServiceLocator.getInstance().getBean(UserSettingsService.class)).getMaxHistory();

		RecentQueriesService service = (RecentQueriesService) ServiceLocator.getInstance().getBean(RecentQueriesService.class);

		List<RecentQueriesService.RecentQuery> list;
		User user = getModel().getObject();

		if (mineTab)
			list = service.getMyRecentServerQueries(user.getUsername(), max);
		else
			list = service.getRecentServerQueries(max);

		java.time.format.DateTimeFormatter fmt = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

		ZoneId zid = ZoneId.systemDefault();
		try {
			if (user.getZoneId() != null)
				zid = ZoneId.of(user.getZoneId());
		} catch (Exception e) {
			logger.error(e);
		}

		List<ServerQueryItem> result = new ArrayList<>();
		for (RecentQueriesService.RecentQuery r : list) {
			String date = r.startedAt() != null ? r.startedAt().atZoneSameInstant(zid).format(fmt) : "";
			String range = DateRange.estimate(r.parameters() != null ? r.parameters().get("fromDate") : null, r.startedAt()).getLabel();
			result.add(new ServerQueryItem(r.id(), r.question(), r.userId(), date, range, r.result()));
		}
		this.items = result;
	}

	protected void onSearch(String auditId, String question) {
		PageParameters params = new PageParameters();
		params.add("query", question);
		// lets DemoHomePage show the response already downloaded from the server
		if (auditId != null)
			params.add("auditId", auditId);
		setResponsePage(new DemoHomePage(params));
	}

	protected boolean isAdmin() {
		return getUserDBService().isAdmin(getModel().getObject());
	}

	protected boolean isRoot() {
		return getUserDBService().isRoot(getModel().getObject());
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}
}
