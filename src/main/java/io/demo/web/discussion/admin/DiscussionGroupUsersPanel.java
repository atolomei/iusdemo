package io.demo.web.discussion.admin;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.Logger;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.demo.web.panel.MultipleSelectorPanel;
import io.demo.web.panel.DiscussionListItemPanel;
import io.wktui.form.FormState;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.menu.NavDropDownMenu;
import io.wktui.nav.toolbar.AjaxButtonToolbarItem;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;
import wktui.base.InvisiblePanel;
import wktui.base.ModelPanel;

/**
 * Members of a {@link DiscussionGroup}: toolbar, list of current members (with
 * "remove") and a selector panel to add more members.
 *
 * Based on dellemuse ArtExhibitionGuideContentsPanel.
 */
public class DiscussionGroupUsersPanel extends ModelPanel<DiscussionGroup> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionGroupUsersPanel.class.getName());

	private List<IModel<DiscussionUser>> members;
	private List<IModel<DiscussionUser>> candidates;

	private FormState state = FormState.VIEW;

	private WebMarkupContainer listToolbarContainer;
	private ListPanel<DiscussionUser> itemsPanel;
	private WebMarkupContainer addContainerButtons;
	private MultipleSelectorPanel<DiscussionUser> multipleSelector;

	
	private Boolean discussionGroupAdminSessionUser = null;
	
	

	protected boolean isAdmin(Optional<User> model) {

		if (model.isEmpty())
			return false;
		
		return getUserDBService().isAdmin(model.get());
	}

	
	protected boolean isRoot(Optional<User> model) {

		if (model.isEmpty())
			return false;
		
		return getUserDBService().isRoot(model.get());
	}
	
	/** which users of the group the panel manages */
	public enum Mode {
		MEMBERS, ADMINISTRATORS
	}

	private final Mode mode;
	private String errorMessage;

	

	public DiscussionGroupUsersPanel(String id, IModel<DiscussionGroup> model) {
		this(id, model, Mode.MEMBERS);
	}

	public DiscussionGroupUsersPanel(String id, IModel<DiscussionGroup> model, Mode mode) {
		super(id, model);
		this.mode = mode == null ? Mode.MEMBERS : mode;
		setOutputMarkupId(true);
	}

	public Mode getMode() {
		return this.mode;
	}

	private boolean isAdmins() {
		return this.mode == Mode.ADMINISTRATORS;
	}

	private List<DiscussionUser> getGroupUsers(DiscussionGroup g) {
		return isAdmins() ? g.getAdministrators() : g.getMembers();
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new Label("title", getLabel(isAdmins() ? "administrators" : "members")));

		Label error = new Label("error", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return DiscussionGroupUsersPanel.this.errorMessage;
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return DiscussionGroupUsersPanel.this.errorMessage != null;
			}
		};
		error.setOutputMarkupPlaceholderTag(true);
		add(error);

		loadLists();

		//addListToolbar();
		addItems();
		addSelector();
		
		
		WebMarkupContainer infoContainer = new WebMarkupContainer("infoContainer") {
			public boolean isVisible() {
				return ! (isRoot( getSessionUser() ) || isAdmin(   getSessionUser() ));
			}
		};
		
		add(infoContainer);
		
		infoContainer.add(new Label("info", getLabel("only-admins").getObject()));

		
		
	}

	public FormState getState() {
		return this.state;
	}

	public void setState(FormState state) {
		this.state = state;
	}

	/* ------------------------------------------------------------------ */

	protected java.util.Optional<io.demo.model.User> getSessionUser() {
		return io.demo.web.WebSessionUser.get();
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}

	protected boolean isAdmin() {
		return getUserDBService().isAdmin(getSessionUser().get());
	}

	protected boolean isRoot() {
		return getUserDBService().isRoot(getSessionUser().get());
	}
	
	
	protected void onMemberAdd(IModel<DiscussionUser> model, AjaxRequestTarget target) {
		this.errorMessage = null;
		try {
			String gid = getModel().getObject().getKbeeid();
			String uid = model.getObject().getKbeeid();
			DiscussionGroup g = isAdmins() ? getAteneoDataService().addAdministrator(gid, uid) : getAteneoDataService().addMember(gid, uid);
			getModel().setObject(g);
			loadLists();
		} catch (Exception e) {
			logger.error(e);
			this.errorMessage = e.getMessage();
		}
		refresh(target);
	}

	protected void onMemberRemove(IModel<DiscussionUser> model, AjaxRequestTarget target) {
		this.errorMessage = null;
		try {
			String gid = getModel().getObject().getKbeeid();
			String uid = model.getObject().getKbeeid();
			DiscussionGroup g = isAdmins() ? getAteneoDataService().removeAdministrator(gid, uid) : getAteneoDataService().removeMember(gid, uid);
			getModel().setObject(g);
			loadLists();
		} catch (IllegalStateException e) {
			// e.g. last administrator
			this.errorMessage = getLabel("last-admin").getObject();
		} catch (Exception e) {
			logger.error(e);
			this.errorMessage = e.getMessage();
		}
		refresh(target);
	}

	protected void refresh(AjaxRequestTarget target) {
		target.add(get("error"));
		target.add(this.itemsPanel);
		target.add(this.addContainerButtons);
	}

	protected IModel<String> getUserTitle(DiscussionUser u) {
		StringBuilder sb = new StringBuilder();
		sb.append(u.getSortName() != null ? u.getSortName() : (u.getDisplayName() != null ? u.getDisplayName() : ""));
	
		boolean isAdmin = this.getModel().getObject().getAdministrators().stream().filter(x -> x.getLocalId().equals(u.getLocalId())).findFirst().isPresent();
		if (isAdmin)
			sb.append(" <span class=\"small text-secondary\">(" + getLabel("admin").getObject() + ")</span>");

		return Model.of(sb.toString());
	}

	/** (re)loads members and candidates (users that are not members) in place */
	protected void loadLists() {

		if (this.members == null)
			this.members = new ArrayList<IModel<DiscussionUser>>();
		if (this.candidates == null)
			this.candidates = new ArrayList<IModel<DiscussionUser>>();

		this.members.clear();
		this.candidates.clear();

		DiscussionGroup g = getModel().getObject();
		if (g == null)
			return;

		// current users of this panel (members or administrators), sorted by lastname,
		// firstname
		List<DiscussionUser> current = new ArrayList<>(getGroupUsers(g));
		current.sort(DiscussionUser.BY_NAME);
		current.forEach(u -> this.members.add(Model.of(u)));

		// candidates: any user not already in the list (the service adds the membership
		// when a user is made administrator). getUsers() is already sorted by the
		// database.
		Set<String> ids = current.stream().map(DiscussionUser::getKbeeid).collect(Collectors.toSet());
		getAteneoDataService().getUsers().stream().filter(u -> !ids.contains(u.getKbeeid())).forEach(u -> this.candidates.add(Model.of(u)));
	}

	/* ------------------------------------------------------------------ */

	private void addListToolbar() {

		this.listToolbarContainer = new WebMarkupContainer("listToolbarContainer");
		this.listToolbarContainer.setOutputMarkupId(true);
		add(this.listToolbarContainer);

		List<ToolbarItem> list = getListToolbarItems();

		if (list != null && list.size() > 0) {
			Toolbar toolbarItems = new Toolbar("listToolbar");
			list.forEach(t -> toolbarItems.addItem(t));
			this.listToolbarContainer.add(toolbarItems);
		} else {
			this.listToolbarContainer.add(new InvisiblePanel("listToolbar"));
		}
	}

	

	public boolean isDiscussionGroupAdminSessionUser() {

		if (discussionGroupAdminSessionUser != null)
			return discussionGroupAdminSessionUser.booleanValue();
		this.discussionGroupAdminSessionUser = Boolean.valueOf(getModel().getObject().getAdministrators().stream().filter(u -> u.getLocalId().equals(getSessionUser().get().getId())).findAny().isPresent());
		return discussionGroupAdminSessionUser.booleanValue();

	}

	protected List<ToolbarItem> getListToolbarItems() {

		List<ToolbarItem> list = new ArrayList<ToolbarItem>();

		AjaxButtonToolbarItem<DiscussionGroup> add = new AjaxButtonToolbarItem<DiscussionGroup>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onCick(AjaxRequestTarget target) {
				setState(FormState.EDIT);
				target.add(DiscussionGroupUsersPanel.this.addContainerButtons);
			}

			public boolean isEnabled() {

				if (isRoot() || isAdmin())
					return true;

				return isDiscussionGroupAdminSessionUser();
			}

			@Override
			public IModel<String> getButtonLabel() {
				return DiscussionGroupUsersPanel.this.getLabel(isAdmins() ? "add-administrator" : "add-member");
			}
		};

		add.setAlign(Align.TOP_LEFT);
		list.add(add);

		return list;
	}

	private void addItems() {

		this.itemsPanel = new ListPanel<DiscussionUser>("items") {

			private static final long serialVersionUID = 1L;

			@Override
			public List<IModel<DiscussionUser>> getItems() {
				return DiscussionGroupUsersPanel.this.members;
			}

			@Override
			public IModel<String> getItemLabel(IModel<DiscussionUser> model) {
				return Model.of(model.getObject().getDisplayName() != null ? model.getObject().getDisplayName() : "");
			}

			@Override
			protected Panel getListItemPanel(IModel<DiscussionUser> model, ListPanelMode mode) {

				return new DiscussionListItemPanel<DiscussionUser>("row-element", model) {
					private static final long serialVersionUID = 1L;

					@Override
					public IModel<String> getTitle() {
						return DiscussionGroupUsersPanel.this.getUserTitle(getModel().getObject());
					}

					@Override
					protected boolean isClickable() {
						return false;
					}

					@Override
					protected WebMarkupContainer getMenu(String id) {
						return DiscussionGroupUsersPanel.this.getMenu(id, getModel());
					}

					@Override
					public String getIconCss() {
						// TODO Auto-generated method stub
						return null;
					}
				};
			}
		};

		this.itemsPanel.setListPanelMode(ListPanelMode.TITLE);
		this.itemsPanel.setLiveSearch(false);
		this.itemsPanel.setSettings(false);
		this.itemsPanel.setHasExpander(false);
		addOrReplace(this.itemsPanel);
	}

	protected WebMarkupContainer getMenu(String id, IModel<DiscussionUser> model) {

		NavDropDownMenu<DiscussionUser> menu = new NavDropDownMenu<DiscussionUser>(id, model, null);
		menu.setOutputMarkupId(true);

		menu.setTitleCss("d-block-inline d-sm-block-inline d-md-block-inline d-lg-none d-xl-none d-xxl-none ps-1 pe-1");
		menu.setIconCss("fa-solid fa-ellipsis d-block-inline d-sm-block-inline d-md-block-inline d-lg-block-inline d-xl-block-inline d-xxl-block-inline ps-1 pe-1");

		if (isDiscussionGroupAdminSessionUser() || isRoot() || isAdmin()) {

			menu.addItem(new io.wktui.nav.menu.MenuItemFactory<DiscussionUser>() {
				private static final long serialVersionUID = 1L;

				@Override
				public MenuItemPanel<DiscussionUser> getItem(String id) {
					return new AjaxLinkMenuItem<DiscussionUser>(id, model) {
						private static final long serialVersionUID = 1L;

						@Override
						public void onClick(AjaxRequestTarget target) {
							DiscussionGroupUsersPanel.this.onMemberRemove(getModel(), target);
						}

						@Override
						public IModel<String> getLabel() {
							return DiscussionGroupUsersPanel.this.getLabel(isAdmins() ? "remove-administrator" : "remove");
						}
					};
				}
			});
		}

		return menu;
	}

	private void addSelector() {

		this.addContainerButtons = new WebMarkupContainer("addContainerButtons");
		this.addContainerButtons.setOutputMarkupId(true);
		add(this.addContainerButtons);
 
		AjaxLink<Void> add = new AjaxLink<Void>("add") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				setState(FormState.EDIT);
				target.add(DiscussionGroupUsersPanel.this.addContainerButtons);
			}

			@Override
			public boolean isVisible() {
				
				
				if (getState() != FormState.VIEW)
					return false;
				
				if (isRoot() || isAdmin())	
					return true;
				
				return isDiscussionGroupAdminSessionUser();
			}
			
		};

		AjaxLink<Void> close = new AjaxLink<Void>("close") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				setState(FormState.VIEW);
				target.add(DiscussionGroupUsersPanel.this.addContainerButtons);
			}

			@Override
			public boolean isVisible() {
				return getState() == FormState.EDIT;
			}
		};

		this.addContainerButtons.add(add);
		this.addContainerButtons.add(close);

 
		
		this.multipleSelector = new MultipleSelectorPanel<DiscussionUser>("multipleSelector", this.candidates) {

			private static final long serialVersionUID = 1L;

			@Override
			protected IModel<String> getTitle() {
				return DiscussionGroupUsersPanel.this.getLabel("users");
			}

			@Override
			public boolean isVisible() {
				return getState() == FormState.EDIT;
			}

			@Override
			protected IModel<String> getObjectTitle(IModel<DiscussionUser> model) {
				return DiscussionGroupUsersPanel.this.getUserTitle(model.getObject());
			}

			@Override
			protected void onObjectSelect(IModel<DiscussionUser> model, AjaxRequestTarget target) {
				DiscussionGroupUsersPanel.this.onMemberAdd(model, target);
			}
		};
		this.multipleSelector.setOutputMarkupPlaceholderTag(true);
		this.addContainerButtons.add(this.multipleSelector);
	}

	protected DiscussionDataService getAteneoDataService() {
		return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	}
}
