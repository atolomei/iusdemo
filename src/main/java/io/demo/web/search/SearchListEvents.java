package io.demo.web.search;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.wktui.event.SimpleAjaxWicketEvent;

/**
 * Events fired by {@link SearchListBrowserToolbar} and
 * {@link SearchListDropdownMenu}; listened by the {@link SearchPage}.
 */
public final class SearchListEvents {

	private SearchListEvents() {
	}

	/** the order selector changed */
	public static class OrderEvent extends SimpleAjaxWicketEvent {
		private final SearchOrder order;

		public OrderEvent(SearchOrder order, AjaxRequestTarget target) {
			super(null, target);
			this.order = order;
		}

		public SearchOrder getOrder() {
			return order;
		}
	}

	/** the view mode (title / expanded) changed */
	public static class ViewModeEvent extends SimpleAjaxWicketEvent {
		private final SearchListViewMode viewMode;

		public ViewModeEvent(SearchListViewMode viewMode, AjaxRequestTarget target) {
			super(null, target);
			this.viewMode = viewMode;
		}

		public SearchListViewMode getViewMode() {
			return viewMode;
		}
	}

	/** the items per page changed */
	public static class PageSizeEvent extends SimpleAjaxWicketEvent {
		private final int pageSize;

		public PageSizeEvent(int pageSize, AjaxRequestTarget target) {
			super(null, target);
			this.pageSize = pageSize;
		}

		public int getPageSize() {
			return pageSize;
		}
	}

	/** previous / next page */
	public static class NavigationEvent extends SimpleAjaxWicketEvent {
		public enum Direction {
			PREVIOUS, NEXT
		}

		private final Direction direction;

		public NavigationEvent(Direction direction, AjaxRequestTarget target) {
			super(null, target);
			this.direction = direction;
		}

		public Direction getDirection() {
			return direction;
		}
	}

	/** the applied filters changed through ajax */
	public static class FiltersEvent extends SimpleAjaxWicketEvent {
		public FiltersEvent(AjaxRequestTarget target) {
			super(null, target);
		}
	}

	/** show / hide the filters panel */
	public static class LayoutEvent extends SimpleAjaxWicketEvent {
		public LayoutEvent(AjaxRequestTarget target) {
			super(null, target);
		}
	}
}
