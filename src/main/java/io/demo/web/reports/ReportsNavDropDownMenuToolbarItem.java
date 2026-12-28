package io.demo.web.reports;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;

import io.wktui.event.MenuAjaxEvent;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.menu.SeparatorMenuItem;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Dropdown menu of the {@link ReportsPage}, each entry shows one of the reports
 * (fires a {@link MenuAjaxEvent} with the tab name).
 */
public class ReportsNavDropDownMenuToolbarItem extends DropDownMenuToolbarItem<Void> {

	private static final long serialVersionUID = 1L;

	public ReportsNavDropDownMenuToolbarItem(String id, IModel<String> title, Align align) {
		super(id, null, title, align);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		addPanelItem(ReportsPage.TAB_USAGE);
		addPanelItem(ReportsPage.TAB_USAGE_USERS);
		addPanelItem(ReportsPage.TAB_USER_ACTIVITY);
		addSeparator();
		addPanelItem(ReportsPage.TAB_VISITS);
		addPanelItem(ReportsPage.TAB_QUERIES);
		addPanelItem(ReportsPage.TAB_FEEDBACK);
		addSeparator();
		addPanelItem(ReportsPage.TAB_TOKENS);
	}

	private void addSeparator() {
		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {
				return new SeparatorMenuItem<Void>(id);
			}
		});
	}

	/** the label key of each entry is the tab name */
	private void addPanelItem(final String tabName) {

		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {

				return new AjaxLinkMenuItem<Void>(id, null) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						fire(new MenuAjaxEvent(tabName, target));
					}

					@Override
					public IModel<String> getLabel() {
						return getLabel(tabName);
					}
				};
			}
		});
	}
}
