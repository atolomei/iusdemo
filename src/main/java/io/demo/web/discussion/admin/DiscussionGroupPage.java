package io.demo.web.discussion.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.model.Icons;
import io.demo.model.Role;
import io.demo.model.User;
 
import io.demo.web.page.DiscussionObjectPage;
import io.wktui.error.ErrorPanel;
import io.wktui.event.MenuAjaxEvent;
import io.wktui.event.UIEvent;
import io.wktui.nav.breadcrumb.BCElement;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.breadcrumb.HREFBCElement;
import io.wktui.nav.toolbar.AjaxButtonToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import wktui.base.INamedTab;
import wktui.base.NamedTab;

/**
 * Page to view/edit a {@link DiscussionGroup}. Mounted on /qi/group/${id}
 *
 * Internal panels: information ({@link #TAB_INFO}) and members
 * ({@link #TAB_MEMBERS}). The initial panel can be set with the "tab" page
 * parameter, e.g. /qi/group/mock-group-1?tab=members
 *
 * Uses the markup of {@link DiscussionObjectPage}.
 */
@AuthorizeInstantiation({ Role.ROLE_USER })
@MountPath("/discussion/group/${id}")
public class DiscussionGroupPage extends DiscussionObjectPage<DiscussionGroup> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionGroupPage.class.getName());

	public static final String TAB_INFO = "info";
	public static final String TAB_MEMBERS = "members";

	private DiscussionGroupEditor editor;
	private DiscussionGroupUsersPanel usersPanel;

	public DiscussionGroupPage(PageParameters parameters) {
		super(parameters);
	}

	public DiscussionGroupPage(IModel<DiscussionGroup> model) {
		super(model);
		if (model != null && model.getObject() != null)
			getPageParameters().set(PARAM_ID, model.getObject().getKbeeid());
	}

	/** opens the page showing the given internal panel */
	public DiscussionGroupPage(IModel<DiscussionGroup> model, String startTab) {
		this(model);
		setStartTab(startTab);
	}


	@Override
	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		// Role role = ouser.get().getRole();
		// if (role == null)
		// return false;

		// return role == Role.SYSADMIN || role == Role.ADMIN || role == Role.USER;

		return true;
	}

	@Override
	protected List<INamedTab> getInternalPanels() {

		List<INamedTab> tabs = new ArrayList<INamedTab>();

		tabs.add(new NamedTab(getLabel("information"), TAB_INFO) {
			private static final long serialVersionUID = 1L;

			@Override
			public WebMarkupContainer getPanel(String panelId) {
				return getEditor(panelId);
			}
		});

		

		
		tabs.add(new NamedTab(getLabel("members"), TAB_MEMBERS) {
			private static final long serialVersionUID = 1L;

			@Override
			public WebMarkupContainer getPanel(String panelId) {
				return getUsersPanel(panelId);
			}
		});

		if (getStartTab() == null)
			setStartTab(TAB_INFO);

		return tabs;
	}

	@Override
	protected List<ToolbarItem> getToolbarItems(INamedTab tab) {

		List<ToolbarItem> items = new ArrayList<ToolbarItem>();

		if (TAB_INFO.equals(tab.getName())) {

			AjaxButtonToolbarItem<DiscussionGroup> edit = new AjaxButtonToolbarItem<DiscussionGroup>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected void onCick(AjaxRequestTarget target) {
					DiscussionGroupPage.this.editor.onEdit(target);
				}

				@Override
				public IModel<String> getButtonLabel() {
					return DiscussionGroupPage.this.getLabel("edit");
				}

				@Override
				public boolean isVisible() {
					return DiscussionGroupPage.this.editor != null && DiscussionGroupPage.this.editor.hasWritePermission();
				}
			};
			edit.setAlign(Align.TOP_LEFT);
			items.add(edit);
		}

		return items;
	}

	@Override
	protected List<ToolbarItem> getToolbarItems() {
		List<ToolbarItem> items = new ArrayList<ToolbarItem>();
		items.add(new DiscussionGroupNavDropDownMenuToolbarItem("item", getModel(), getLabel("group"), Align.TOP_RIGHT));
		return items;
	}

	@Override
	protected void addListeners() {

		add(new io.wktui.event.WicketEventListener<MenuAjaxEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(MenuAjaxEvent event) {
				logger.debug(event.toString());
				if (TAB_INFO.equals(event.getName()) || TAB_MEMBERS.equals(event.getName()))
					DiscussionGroupPage.this.togglePanel(event.getName(), event.getTarget());
			}

			@Override
			public boolean handle(UIEvent event) {
				return event instanceof MenuAjaxEvent;
			}
		});
	}

	@Override
	protected Panel createHeaderPanel() {

		try {
			BreadCrumb<Void> bc = createBreadCrumb();
			bc.addElement(new HREFBCElement("/discussion/groups", getLabel("groups")));

			String name = (getModel() != null && getModel().getObject() != null) ? getModel().getObject().getName() : null;

			bc.addElement(new BCElement((name != null && !name.isBlank()) ? Model.of(name) : getLabel("group")));

			io.demo.web.panel.JumboPageHeaderPanel<Void> ph = new io.demo.web.panel.JumboPageHeaderPanel<Void>("page-header", null, ((name != null && !name.isBlank()) ? Model.of(name) : getLabel("group")));

			ph.setContext(getLabel("group"));
			ph.setBreadCrumb(bc);
			ph.setIcon(Icons.DiscussionGroup);
			ph.setHeaderCss("mb-0 pb-2 border-none");
			return ph;

		} catch (Exception e) {
			logger.error(e);
			return (new ErrorPanel("page-header", e));
		}
	}

	@Override
	protected Optional<DiscussionGroup> getObject(String id) {
		return getDiscussionGroupsDataService().getDiscussionGroup(id);
	}

	@Override
	protected IModel<DiscussionGroup> createModel(DiscussionGroup object) {
		return new DiscussionGroupModel(object);
	}

	@Override
	protected IModel<String> getObjectNotFoundMessage() {
		return getLabel("group-not-found");
	}

	

	private DiscussionGroupEditor getEditor(String id) {
		if (this.editor == null)
			this.editor = new DiscussionGroupEditor(id, getModel());
		return this.editor;
	}

	private DiscussionGroupUsersPanel getUsersPanel(String id) {
		if (this.usersPanel == null)
			this.usersPanel = new DiscussionGroupUsersPanel(id, getModel());
		return this.usersPanel;
	}
}
