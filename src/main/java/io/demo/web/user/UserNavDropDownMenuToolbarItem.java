package io.demo.web.user;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;

import io.demo.model.User;
import io.wktui.event.MenuAjaxEvent;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Dropdown menu of the {@link UserPage}, each entry shows one of the internal
 * panels of the page (fires a {@link MenuAjaxEvent} with the panel name).
 */
public class UserNavDropDownMenuToolbarItem extends DropDownMenuToolbarItem<User> {

	private static final long serialVersionUID = 1L;

	public UserNavDropDownMenuToolbarItem(String id, IModel<User> model, IModel<String> title, Align align) {
		super(id, model, title, align);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		addPanelItem(UserPage.TAB_INFO, "information");
		addPanelItem(UserPage.TAB_PASSWORD, "password");
		addPanelItem(UserPage.TAB_NOTIFICATIONS, "notifications");
		addPanelItem(UserPage.TAB_PREFERENCES, "preferences");
	}

	private void addPanelItem(final String panelName, final String labelKey) {

		addItem(new MenuItemFactory<User>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<User> getItem(String id) {

				return new AjaxLinkMenuItem<User>(id, getModel()) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						fire(new MenuAjaxEvent(panelName, target));
					}

					@Override
					public IModel<String> getLabel() {
						return getLabel(labelKey);
					}
				};
			}
		});
	}
}
