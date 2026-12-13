package io.demo.web.discussion.post;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.discussion.model.DiscussionStatus;
import wktui.base.BasePanel;

/**
 * Shows the status of a discussion post and, if {@code clickable}, a simple
 * link to close or reopen it. The change is delegated to the container through
 * {@link #onToggle(AjaxRequestTarget)}.
 */
public class DiscussionPostStatusPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final IModel<DiscussionStatus> status;
	private final boolean clickable;

	public DiscussionPostStatusPanel(String id, IModel<DiscussionStatus> status, boolean clickable) {
		super(id);
		this.status = status;
		this.clickable = clickable;
		setOutputMarkupPlaceholderTag(true);
	}

	/** called when the user clicks close/reopen (only if clickable); the container does the work */
	protected void onToggle(AjaxRequestTarget target) {
	}

	private boolean isClosed() {
		return status.getObject() == DiscussionStatus.CLOSED;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		Label badge = new Label("status", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return getLabel(isClosed() ? "closed" : "open").getObject();
			}
		});
		badge.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isClosed() ? "badge color-bg-close" : "badge text-bg-success";
			}
		}));
		add(badge);

		AjaxLink<Void> link = new AjaxLink<Void>("link") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				if (clickable)
					DiscussionPostStatusPanel.this.onToggle(target);
			}
		};
		link.setVisible(clickable);
		add(link);

		link.add(new Label("linkLabel", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return getLabel(isClosed() ? "reopen" : "close").getObject();
			}
		}));
	}

	@Override
	public void onDetach() {
		super.onDetach();
		status.detach();
	}
}
