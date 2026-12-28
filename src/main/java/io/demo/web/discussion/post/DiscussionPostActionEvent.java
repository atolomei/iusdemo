package io.demo.web.discussion.post;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.wktui.event.SimpleAjaxWicketEvent;

/** Fired by {@link DiscussionPostDropDownMenu}; listened by {@link DiscussionPostPage}. */
public class DiscussionPostActionEvent extends SimpleAjaxWicketEvent {

	public enum Action {
		TOGGLE_STATUS, TOGGLE_UPVOTE, REPORT, DELETE, MARK_DUPLICATE
	}

	private final Action action;

	public DiscussionPostActionEvent(Action action, AjaxRequestTarget target) {
		super(action.name(), target);
		this.action = action;
	}

	public Action getAction() {
		return action;
	}
}
