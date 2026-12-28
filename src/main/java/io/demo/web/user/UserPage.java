package io.demo.web.user;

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
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.web.page.DemoObjectPage;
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
 * Page to view/edit a {@link User}. Mounted on /user/${id}
 * 
 * Internal panels: information ({@link #TAB_INFO}) and password
 * ({@link #TAB_PASSWORD}). The initial panel can be set with the "tab" page
 * parameter, e.g. /user/12?tab=password
 * 
 * Uses the markup of {@link DemoObjectPage}.
 */
@AuthorizeInstantiation({ "ROLE_USER" })
@MountPath("/user/${id}")
public class UserPage extends DemoObjectPage<User> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(UserPage.class.getName());

	public static final String TAB_INFO = "info";
	public static final String TAB_PASSWORD = "password";
	public static final String TAB_NOTIFICATIONS = "notifications";
	public static final String TAB_PREFERENCES = "preferences";

	private UserEditor editor;
	private UserPasswordEditor passwordEditor;
	private UserNotificationsEditor notificationsEditor;
	private UserPreferencesEditor preferencesEditor;

	private boolean isMyAccount = false;

	public UserPage(PageParameters parameters) {
		super(parameters);
		Long id = parameters.get(PARAM_ID).toOptionalLong();
		if (id != null && getSessionUser().isPresent() && id.equals(getSessionUser().get().getId()))
			this.isMyAccount = true;
	}

	public UserPage(IModel<User> model) {
		this(model, false);
	}

	public UserPage(IModel<User> model, boolean isMyAccount) {
		super(model);
		this.isMyAccount = isMyAccount;
		if (model != null && model.getObject() != null)
			getPageParameters().set(PARAM_ID, model.getObject().getId());
	}

	/** opens the page showing the given internal panel */
	public UserPage(IModel<User> model, boolean isMyAccount, String startTab) {
		this(model, isMyAccount);
		setStartTab(startTab);
	}

	public boolean isMyAccount() {
		return this.isMyAccount;
	}

	@Override
	protected Optional<User> getObject(Long id) {
		return getUserDBService().findById(id);
	}

	@Override
	protected IModel<String> getObjectNotFoundMessage() {
		return Model.of("User not found");
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		if (getModel() == null || getModel().getObject() == null)
			return false;

		// a user can always see his own page
		if (ouser.get().getId() != null && ouser.get().getId().equals(getModel().getObject().getId()))
			return true;

		Role role = ouser.get().getRole();
		if (role == null)
			return false;

		return role == Role.SYSADMIN || role == Role.ADMIN;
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

		tabs.add(new NamedTab(getLabel("password"), TAB_PASSWORD) {
			private static final long serialVersionUID = 1L;

			@Override
			public WebMarkupContainer getPanel(String panelId) {
				return getPasswordEditor(panelId);
			}
		});

		tabs.add(new NamedTab(getLabel("notifications"), TAB_NOTIFICATIONS) {
			private static final long serialVersionUID = 1L;

			@Override
			public WebMarkupContainer getPanel(String panelId) {
				return getNotificationsEditor(panelId);
			}
		});

		tabs.add(new NamedTab(getLabel("preferences"), TAB_PREFERENCES) {
			private static final long serialVersionUID = 1L;

			@Override
			public WebMarkupContainer getPanel(String panelId) {
				return getPreferencesEditor(panelId);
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

			AjaxButtonToolbarItem<User> edit = new AjaxButtonToolbarItem<User>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected void onCick(AjaxRequestTarget target) {
					UserPage.this.editor.onEdit(target);
				}

				@Override
				public IModel<String> getButtonLabel() {
					return getLabel("edit");
				}

				@Override
				public boolean isVisible() {
					return UserPage.this.editor != null && UserPage.this.editor.hasWritePermission();
				}
			};
			edit.setAlign(Align.TOP_LEFT);
			items.add(edit);

		} else if (TAB_PASSWORD.equals(tab.getName())) {

			AjaxButtonToolbarItem<User> edit = new AjaxButtonToolbarItem<User>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected void onCick(AjaxRequestTarget target) {
					UserPage.this.passwordEditor.onEdit(target);
				}

				@Override
				public IModel<String> getButtonLabel() {
					return getLabel("update-password");
				}

				@Override
				public boolean isVisible() {
					return UserPage.this.passwordEditor != null && UserPage.this.passwordEditor.hasWritePermission();
				}
			};
			edit.setAlign(Align.TOP_LEFT);
			items.add(edit);
		

	} else if (TAB_NOTIFICATIONS.equals(tab.getName())) {

		AjaxButtonToolbarItem<User> edit = new AjaxButtonToolbarItem<User>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onCick(AjaxRequestTarget target) {
				UserPage.this.notificationsEditor.onEdit(target);
			}

			@Override
			public IModel<String> getButtonLabel() {
				return getLabel("edit");
			}

			@Override
			public boolean isVisible() {
				return UserPage.this.notificationsEditor != null && UserPage.this.notificationsEditor.hasWritePermission();
			}
		};
		edit.setAlign(Align.TOP_LEFT);
		items.add(edit);
	}
	

		if (TAB_PREFERENCES.equals(tab.getName())) {

			AjaxButtonToolbarItem<User> edit = new AjaxButtonToolbarItem<User>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected void onCick(AjaxRequestTarget target) {
					UserPage.this.preferencesEditor.onEdit(target);
				}

				@Override
				public IModel<String> getButtonLabel() {
					return getLabel("edit");
				}

				@Override
				public boolean isVisible() {
					return UserPage.this.preferencesEditor != null && UserPage.this.preferencesEditor.hasWritePermission();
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
		items.add(new UserNavDropDownMenuToolbarItem("item", getModel(), getLabel("user"), Align.TOP_RIGHT));
		return items;
	}

	@Override
	protected void addListeners() {

		add(new io.wktui.event.WicketEventListener<MenuAjaxEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(MenuAjaxEvent event) {
				logger.debug(event.toString());
				if (TAB_INFO.equals(event.getName()) || TAB_PASSWORD.equals(event.getName()) || TAB_NOTIFICATIONS.equals(event.getName()) || TAB_PREFERENCES.equals(event.getName()))
					UserPage.this.togglePanel(event.getName(), event.getTarget());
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

			if (isRoot(getSessionUser()) || isAdmin(getSessionUser())) {
				bc.addElement(new HREFBCElement("/users", getLabel("users")));
			}
			bc.addElement(new BCElement(Model.of(getModel().getObject().getDisplayname())));

			String name = getModel().getObject().getDisplayname();

			io.demo.web.panel.JumboPageHeaderPanel<Void> ph = new io.demo.web.panel.JumboPageHeaderPanel<Void>("page-header", null, ((name != null && !name.isBlank()) ? Model.of(name) : getLabel("user")));

			ph.setContext(getLabel("user"));
			ph.setBreadCrumb(bc);
			ph.setIcon(User.getIcon());
			ph.setHeaderCss("mb-0 pb-2 border-none");
			return ph;

		} catch (Exception e) {
			logger.error(e);
			return (new ErrorPanel("page-header", e));
		}
	}

	private UserEditor getEditor(String id) {
		if (this.editor == null)
			this.editor = new UserEditor(id, getModel());
		return this.editor;
	}

	private UserPasswordEditor getPasswordEditor(String id) {
		if (this.passwordEditor == null)
			this.passwordEditor = new UserPasswordEditor(id, getModel());
		return this.passwordEditor;
	}

	private UserPreferencesEditor getPreferencesEditor(String id) {
		if (this.preferencesEditor == null)
			this.preferencesEditor = new UserPreferencesEditor(id, getModel());
		return this.preferencesEditor;
	}

	private UserNotificationsEditor getNotificationsEditor(String id) {
		if (this.notificationsEditor == null)
			this.notificationsEditor = new UserNotificationsEditor(id, getModel());
		return this.notificationsEditor;
	}
}