package io.demo.web.discussion.post;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.wktui.event.SimpleAjaxWicketEvent;

/** Fired by {@link DiscussionResponseDropDownMenu}; listened by {@link DiscussionPostPage}. */
public class DiscussionResponseActionEvent extends SimpleAjaxWicketEvent {

	public enum Action {
		TOGGLE_UPVOTE, TOGGLE_HIGHLIGHT, MARK_INAPPROPRIATE, REPORT, DELETE
	}

	private final Action action;
	private final String responseId;

	public DiscussionResponseActionEvent(Action action, String responseId, AjaxRequestTarget target) {
		super(action.name(), target);
		this.action = action;
		this.responseId = responseId;
	}

	public Action getAction() {
		return action;
	}

	public String getResponseId() {
		return responseId;
	}
}
