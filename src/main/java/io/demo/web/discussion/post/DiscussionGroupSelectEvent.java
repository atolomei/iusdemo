package io.demo.web.discussion.post;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.wktui.event.SimpleAjaxWicketEvent;

/**
 * Fired by the {@link DiscussionGroupsContainer} when a group is selected. A
 * null group id means "All".
 */
public class DiscussionGroupSelectEvent extends SimpleAjaxWicketEvent {

	private final String groupId;

	public DiscussionGroupSelectEvent(String groupId, AjaxRequestTarget target) {
		super("discussion-group-select", target);
		this.groupId = groupId;
	}

	/** id of the selected group, null for "All" */
	public String getGroupId() {
		return groupId;
	}
}
