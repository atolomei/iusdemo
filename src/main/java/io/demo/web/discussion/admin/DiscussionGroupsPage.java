package io.demo.web.discussion.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.Icons;
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.demo.web.page.DemoBasePage;
import io.demo.web.panel.DiscussionListItemPanel;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.breadcrumb.HREFBCElement;
import io.wktui.nav.menu.LinkMenuItem;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.menu.NavDropDownMenu;
import io.wktui.nav.toolbar.ButtonCreateToolbarItem;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;

/**
 * Page with the list of {@link DiscussionGroup}. Mounted on /qi/groups. Access:
 * SysAdmin or Admin.
 */
@AuthorizeInstantiation({ Role.ROLE_USER })
@MountPath("/discussion/groups")
public class DiscussionGroupsPage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionGroupsPage.class.getName());

	private List<IModel<DiscussionGroup>> list;
	private ListPanel<DiscussionGroup> listPanel;

	public DiscussionGroupsPage() {
		this(new PageParameters());
	}

	public DiscussionGroupsPage(PageParameters parameters) {
		super(parameters);
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		return true;

	}

	public boolean canCreate(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		if (ouser.get().getRole() == Role.SYSADMIN || ouser.get().getRole() == Role.ADMIN)
			return true;

		return false;

	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		this.list = new ArrayList<IModel<DiscussionGroup>>();
		getDiscussionGroupsDataService().getDiscussionGroups().forEach(g -> list.add(new DiscussionGroupModel(g)));

		list.sort((a, b) -> a.getObject().getName().compareToIgnoreCase(b.getObject().getName()));

		// toolbar with a "create" button
		List<ToolbarItem> items = new ArrayList<ToolbarItem>();
		ButtonCreateToolbarItem<DiscussionGroup> create = new ButtonCreateToolbarItem<DiscussionGroup>("item") {
			private static final long serialVersionUID = 1L;

			
			public boolean isVisible() {
				return canCreate(getSessionUser());
			}
			
			
			@Override
			protected void onClick() {
				DiscussionGroupsPage.this.onCreate();
			}
		};

		create.setEnabled(canCreate(getSessionUser()));

		create.setAlign(Align.TOP_LEFT);
		items.add(create);
		add(new Toolbar("toolbar", items));

		// list of groups
		this.listPanel = new ListPanel<DiscussionGroup>("list", list) {
			private static final long serialVersionUID = 1L;

			@Override
			protected Panel getListItemPanel(IModel<DiscussionGroup> model, ListPanelMode mode) {
				return DiscussionGroupsPage.this.getListItemPanel(model);
			}

			@Override
			public IModel<String> getItemLabel(IModel<DiscussionGroup> model) {
				return Model.of(model.getObject().getName() != null ? model.getObject().getName() : "");
			}
		};

		this.listPanel.setHasExpander(false);
		add(this.listPanel);
	
	WebMarkupContainer infoContainer = new WebMarkupContainer("infoContainer") {
			public boolean isVisible() {
				return ! (isRoot( getSessionUser() ) || isAdmin(   getSessionUser() ));
			}
		};
		
		add(infoContainer);
		
		infoContainer.add(new Label("info", getLabel("only-admins").getObject()));
	
	}

	protected Panel getListItemPanel(IModel<DiscussionGroup> model) {

		return new DiscussionListItemPanel<DiscussionGroup>("row-element", model) {
			private static final long serialVersionUID = 1L;

			@Override
			public IModel<String> getTitle() {
				return DiscussionGroupsPage.this.getObjectTitle(getModel().getObject());
			}
 

			
			@Override
			protected void onClick() {
				setResponsePage(new DiscussionGroupPage(getModel()));
			}

			@Override
			protected WebMarkupContainer getMenu(String id) {
				return DiscussionGroupsPage.this.getObjectMenu(id, getModel());
			}



			@Override
			public String getIconCss() {
			
				if (isDiscussionGroupAdminSessionUser(getModel().getObject())) {
					return "fa-utility-fill fa-semibold fa-bookmark me-1 color-admin";
				}
				else if (isDiscussionGroupMemberSessionUser(getModel().getObject())) {
					return "fa-utility-fill fa-semibold fa-bookmark me-1 color-member";
					
				}
				return null;
			}



			@Override
			public String getIconTitle() {
				if (isDiscussionGroupAdminSessionUser(getModel().getObject())) {
					return "admin";
				}
				else if (isDiscussionGroupMemberSessionUser(getModel().getObject())) {
					return "member";
				}
				return null;
			}
		};
	}
	
	protected IModel<String> getObjectTitle(DiscussionGroup g) {
		StringBuilder sb = new StringBuilder();
		
		
		
		 
		
		
		sb.append(g.getName() != null ? g.getName() : "");
		sb.append(" <span class=\"small   text-secondary\"> (" + g.getMembers().size() + ") " + "</span>");
		
		
		//if (!g.isActive())
		//	sb.append(" <span class=\"badge text-bg-secondary\">" + getLabel("inactive").getObject() + "</span>");


		

		
		
		return Model.of(sb.toString());
	}

	
	
	
	public boolean isDiscussionGroupMemberSessionUser(DiscussionGroup g) {
		boolean discussionGroupAdminSessionUser = Boolean.valueOf(g.getMembers().stream().filter(u -> u.getLocalId().equals(getSessionUser().get().getId())).findAny().isPresent());
		return discussionGroupAdminSessionUser;
	}

	
	public boolean isDiscussionGroupAdminSessionUser(DiscussionGroup g) {
		boolean discussionGroupAdminSessionUser = Boolean.valueOf(g.getAdministrators().stream().filter(u -> u.getLocalId().equals(getSessionUser().get().getId())).findAny().isPresent());
		return discussionGroupAdminSessionUser;
	}
	
	
	
	protected WebMarkupContainer getObjectMenu(String id, IModel<DiscussionGroup> model) {

		NavDropDownMenu<DiscussionGroup> menu = new NavDropDownMenu<DiscussionGroup>(id, model, null);
		menu.setOutputMarkupId(true);

		menu.setTitleCss("d-block-inline d-sm-block-inline d-md-block-inline d-lg-none d-xl-none d-xxl-none ps-1 pe-1");
		menu.setIconCss("fa-solid fa-ellipsis d-block-inline d-sm-block-inline d-md-block-inline d-lg-block-inline d-xl-block-inline d-xxl-block-inline ps-1 pe-1");

		// open
		menu.addItem(new io.wktui.nav.menu.MenuItemFactory<DiscussionGroup>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<DiscussionGroup> getItem(String id) {
				return new LinkMenuItem<DiscussionGroup>(id, model) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						setResponsePage(new DiscussionGroupPage(model));
					}

					@Override
					public IModel<String> getLabel() {
						return DiscussionGroupsPage.this.getLabel("open");
					}
				};
			}
		});

		// members
		menu.addItem(new io.wktui.nav.menu.MenuItemFactory<DiscussionGroup>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<DiscussionGroup> getItem(String id) {
				return new LinkMenuItem<DiscussionGroup>(id, model) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						setResponsePage(new DiscussionGroupPage(model, DiscussionGroupPage.TAB_MEMBERS));
					}

					@Override
					public IModel<String> getLabel() {
						return DiscussionGroupsPage.this.getLabel("members");
					}
				};
			}
		});

		return menu;
	}

	protected void onCreate() {
		try {
			DiscussionGroup g = getDiscussionGroupsDataService().createDiscussionGroup(getLabel("new-group").getObject());
			setResponsePage(new DiscussionGroupPage(new DiscussionGroupModel(g)));
		} catch (Exception e) {
			logger.error(e);
		}
	}

	@Override
	protected Panel createHeaderPanel() {
		try {
			BreadCrumb<Void> bc = createBreadCrumb();
			bc.addElement(new HREFBCElement("/discussion/groups", getLabel("groups")));
			io.demo.web.panel.JumboPageHeaderPanel<Void> ph = new io.demo.web.panel.JumboPageHeaderPanel<Void>("page-header", null, getLabel("groups"));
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
	public void onDetach() {
		super.onDetach();
		if (list != null)
			list.forEach(m -> m.detach());
	}

	public DiscussionDataService getDiscussionGroupsDataService() {
		return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	}

	@Override
	protected void addListeners() {
	}
}
