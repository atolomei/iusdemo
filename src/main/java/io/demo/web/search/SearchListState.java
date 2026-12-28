package io.demo.web.search;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * State shared by the results list, its toolbar and the dropdown menu: order,
 * view mode, page size, layout and the position inside the result set.
 */
public class SearchListState implements Serializable {

	private static final long serialVersionUID = 1L;

	public static final int DEFAULT_PAGE_SIZE = 20;

	private SearchOrder order = SearchOrder.RELEVANCE;
	/** orders offered by the toolbar */
	private List<SearchOrder> orders = new ArrayList<>(Arrays.asList(SearchOrder.values()));
	private SearchListViewMode viewMode = SearchListViewMode.TITLE;
	private Integer pageSize = Integer.valueOf(DEFAULT_PAGE_SIZE);
	/** true -> only the results panel, false -> filters and results panels */
	private boolean onePanel = false;

	/** zero based current page */
	private long page = 0;
	/** negative when not available */
	private long total = -1;

	public List<SearchOrder> getOrders() {
		return orders;
	}

	public void setOrders(List<SearchOrder> orders) {
		this.orders = new ArrayList<>(orders);
	}

	public SearchOrder getOrder() {
		return order;
	}

	public void setOrder(SearchOrder order) {
		this.order = order;
	}

	public SearchListViewMode getViewMode() {
		return viewMode;
	}

	public void setViewMode(SearchListViewMode viewMode) {
		this.viewMode = viewMode;
	}

	public Integer getPageSize() {
		return pageSize;
	}

	public void setPageSize(Integer pageSize) {
		this.pageSize = pageSize;
	}

	public boolean isOnePanel() {
		return onePanel;
	}

	public void setOnePanel(boolean onePanel) {
		this.onePanel = onePanel;
	}

	public long getPage() {
		return page;
	}

	public void setPage(long page) {
		this.page = page;
	}

	public long getTotal() {
		return total;
	}

	public void setTotal(long total) {
		this.total = total;
	}

	public boolean isTotalKnown() {
		return total >= 0;
	}

	/** 1 based index of the first item of the page, 0 if empty */
	public long getFrom() {
		return (isTotalKnown() && total == 0) ? 0 : page * pageSize + 1;
	}

	/** 1 based index of the last item of the page */
	public long getTo() {
		long to = (page + 1) * pageSize;
		return isTotalKnown() ? Math.min(to, total) : to;
	}

	public boolean hasPrevious() {
		return page > 0;
	}

	public boolean hasNext() {
		return isTotalKnown() ? getTo() < total : true;
	}
}
