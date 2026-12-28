package io.demo.web.search;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;

import io.wktui.nav.toolbar.ToolbarItem.Align;
import wktui.base.BasePanel;
import wktui.base.NumberFormatter;

/**
 * Toolbar of the search results list.
 * <p>
 * Left: order selector. Right: previous / range / next, one/two panels toggle,
 * the {@link SearchListDropdownMenu} and the total. Every action fires an event
 * listened by the {@link SearchPage}.
 * </p>
 */
public class SearchListBrowserToolbar extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final IModel<SearchListState> state;

	public SearchListBrowserToolbar(String id, IModel<SearchListState> state) {
		super(id);
		this.state = state;
		setOutputMarkupId(true);
	}

	private SearchListState s() {
		return state.getObject();
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		// ORDER
		DropDownChoice<SearchOrder> order = new DropDownChoice<SearchOrder>("order", new PropertyModel<SearchOrder>(state, "order"), s().getOrders(), new ChoiceRenderer<SearchOrder>("label", "key"));
		order.setNullValid(false);
		order.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				fire(new SearchListEvents.OrderEvent(s().getOrder(), target));
			}
		});
		add(order);

		// NAVIGATION [<prev] from - to [next>]
		WebMarkupContainer nav = new WebMarkupContainer("nav") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !s().isTotalKnown() || s().getTotal() > 0;
			}
		};
		add(nav);

		nav.add(newNavLink("prev", SearchListEvents.NavigationEvent.Direction.PREVIOUS));
		nav.add(new Label("from", () -> String.valueOf(s().getFrom())));
		nav.add(new Label("to", () -> String.valueOf(s().getTo())));
		nav.add(newNavLink("next", SearchListEvents.NavigationEvent.Direction.NEXT));

		// (the one / two panels toggle lives in the page header, see SearchPage)

		// DROPDOWN MENU
		add(new SearchListDropdownMenu("menu", state, Align.TOP_RIGHT));

		// TOTAL
		WebMarkupContainer totalContainer = new WebMarkupContainer("totalContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return s().isTotalKnown();
			}
		};
		totalContainer.add(new Label("total", () -> NumberFormatter.formatNumber(Long.valueOf(s().getTotal()))));
		nav.add(totalContainer);
	
	
	}

	
	private AjaxLink<Void> newNavLink(String id, SearchListEvents.NavigationEvent.Direction direction) {
		AjaxLink<Void> link = new AjaxLink<Void>(id) {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				fire(new SearchListEvents.NavigationEvent(direction, target));
			}

			@Override
			public boolean isEnabled() {
				return direction == SearchListEvents.NavigationEvent.Direction.PREVIOUS ? s().hasPrevious() : s().hasNext();
			}
		};
		link.add(AttributeModifier.append("class", () -> link.isEnabled() ? "" : "disabled"));
		return link;
	}

	@Override
	public void onDetach() {
		super.onDetach();
		state.detach();
	}
}
