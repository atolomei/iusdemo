package io.demo.web.search;

import java.util.Arrays;
import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;

import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.menu.TitleMenuItem;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Dropdown of the search results list with two inline selectors: view mode and
 * items per page. Each selection fires an event listened by the
 * {@link SearchPage}.
 */
public class SearchListDropdownMenu extends DropDownMenuToolbarItem<Void> {

	private static final long serialVersionUID = 1L;

	public static final List<Integer> PAGE_SIZES = Arrays.asList(10, 20, 40, 60, 120, 240, 480);

	private final IModel<SearchListState> state;

	public SearchListDropdownMenu(String id, IModel<SearchListState> state, Align align) {
		super(id, (IModel<Void>) () -> null,null, align);
		this.state = state;
		setMenuAlignEnd(true);
		setIconCss("fal fa-gear");
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {
				return new TitleMenuItem<Void>(id, Model.of("Lista de resultados")) {
					private static final long serialVersionUID = 1L;
				};
			}
		});

		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {
				return new InlineSelectorMenuItem<SearchListViewMode>(id, Model.of("Vista"),
						new PropertyModel<SearchListViewMode>(state, "viewMode"), Arrays.asList(SearchListViewMode.values()),
						new ChoiceRenderer<SearchListViewMode>("label", "key")) {
					private static final long serialVersionUID = 1L;

					@Override
					protected void onSelect(SearchListViewMode value, AjaxRequestTarget target) {
						fire(new SearchListEvents.ViewModeEvent(value, target));
					}
				};
			}
		});

		addItem(new MenuItemFactory<Void>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Void> getItem(String id) {
				return new InlineSelectorMenuItem<Integer>(id, Model.of("Por página"), new PropertyModel<Integer>(state, "pageSize"), PAGE_SIZES,
						new ChoiceRenderer<Integer>()) {
					private static final long serialVersionUID = 1L;

					@Override
					protected void onSelect(Integer value, AjaxRequestTarget target) {
						fire(new SearchListEvents.PageSizeEvent(value, target));
					}
				};
			}
		});
	}

	@Override
	public void onDetach() {
		super.onDetach();
		state.detach();
	}
}
