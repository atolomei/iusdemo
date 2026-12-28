package io.demo.web.event;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.demo.results.DateRange;
import io.demo.results.ReasoningEffortOption;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.wktui.event.SimpleAjaxWicketEvent;

/**
 * WicketAjaxEvent fired by the SearchFormEditor when the user submits a
 * search. Carries the text to search, the search options (date range,
 * subject, reasoning effort) and the {@link AjaxRequestTarget}.
 */
public class SearchEvent extends SimpleAjaxWicketEvent {

	private final String searchText;

	private final DateRange dateRange;
	private final Materia subjectOption;
	private final Juez juez;
	private final ReasoningEffortOption reasoningEffortOption;

	public SearchEvent(String searchText, AjaxRequestTarget target) {
		this(searchText, null, null, null, null, target);
	}

	public SearchEvent(String searchText, DateRange dateRange, Materia subjectOption, Juez juez, ReasoningEffortOption reasoningEffortOption, AjaxRequestTarget target) {
		super(null, target, null);
		this.searchText = searchText;
		this.dateRange = dateRange;
		this.subjectOption = subjectOption;
		this.juez = juez;
		this.reasoningEffortOption = reasoningEffortOption;
	}

	public String getSearchText() {
		return this.searchText;
	}

	public DateRange getDateRange() {
		return this.dateRange;
	}

	public Juez getJuez() {
		return this.juez;
	}

	public Materia getSubjectOption() {
		return this.subjectOption;
	}

	public ReasoningEffortOption getReasoningEffortOption() {
		return this.reasoningEffortOption;
	}

	@Override
	public String toString() {

		return getClass().getSimpleName()
				+ "{ \"searchText\": \"" + getSearchText() + "\""
				+ ", \"dateRange\": \"" + (getDateRange() != null ? getDateRange().getLabel() : "null") + "\""
				+ ", \"reasoningEffortOption\": \"" + (getReasoningEffortOption() != null ? getReasoningEffortOption().getLabel() : "null") + "\""
				+ ", \"subjectOption\": \"" + (getSubjectOption() != null ? getSubjectOption().getLabel() : "null") + "\" }";
	}

}