package io.demo.web.discussion.post;

import java.util.Optional;

import org.apache.wicket.model.IModel;

import io.demo.model.Icons;
import io.demo.model.User;
import io.demo.web.discussion.admin.DiscussionGroupsPage;
import io.demo.web.panel.ObjectModel;
import io.demo.web.user.UserPage;
import io.wktui.nav.menu.LinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Settings dropdown of the {@link DiscussionGroupsContainer}. Entry "Admin"
 * opens the {@link DiscussionGroupsPage} (/discussion/groups).
 */
public class DiscussionGroupsNavDropDownToolbarItem extends DropDownMenuToolbarItem<Void> {

	private static final long serialVersionUID = 1L;

	private IModel<io.demo.model.User> sessionUserModel;

	public Optional<User> getSessionUser() {

		if (sessionUserModel != null)
			return Optional.of(sessionUserModel.getObject());

		Optional<User> o_user = io.demo.web.WebSessionUser.get();

		if (o_user.isEmpty())
			return Optional.empty();

		sessionUserModel = new ObjectModel<User>(o_user.get());

		return Optional.of(sessionUserModel.getObject());
	}

	public IModel<User> getSessionUserModel() {
		if (getSessionUser().isEmpty())
			return null;
		return this.sessionUserModel;
	}

	public void onDetach() {
		super.onDetach();
		if (sessionUserModel != null)
			sessionUserModel.detach();
	}

	public DiscussionGroupsNavDropDownToolbarItem(String id, Align align) {
		super(id, align);
		setIconCss(Icons.Settings);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {

				return new LinkMenuItem<Void>(id) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						UserPage page = new UserPage(new ObjectModel<User>(getSessionUser().get()));
						page.setStartTab(UserPage.TAB_NOTIFICATIONS);
						setResponsePage(page);
					}

					@Override
					public IModel<String> getLabel() {
						return getLabel("mynotifications");
					}
				};
			}
		});

		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {

				return new LinkMenuItem<Void>(id) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						setResponsePage(DiscussionGroupsPage.class);
					}

					@Override
					public IModel<String> getLabel() {
						return getLabel("admin");
					}
				};
			}
		});

	}
}
