package io.demo.web.discussion.admin;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;

import io.demo.discussion.model.DiscussionGroup;
import io.wktui.event.MenuAjaxEvent;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Dropdown menu of the {@link DiscussionGroupPage}, each entry shows one of the
 * internal panels of the page (fires a {@link MenuAjaxEvent} with the panel
 * name).
 */
public class DiscussionGroupNavDropDownMenuToolbarItem extends DropDownMenuToolbarItem<DiscussionGroup> {

	private static final long serialVersionUID = 1L;

	public DiscussionGroupNavDropDownMenuToolbarItem(String id, IModel<DiscussionGroup> model, IModel<String> title, Align align) {
		super(id, model, title, align);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		addPanelItem(DiscussionGroupPage.TAB_INFO, "information");
		addPanelItem(DiscussionGroupPage.TAB_MEMBERS, "members");
	}

	private void addPanelItem(final String panelName, final String labelKey) {

		addItem(new MenuItemFactory<DiscussionGroup>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<DiscussionGroup> getItem(String id) {

				return new AjaxLinkMenuItem<DiscussionGroup>(id, getModel()) {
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
