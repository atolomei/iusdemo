package io.demo.web.discussion.post;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import wktui.base.BasePanel;

/**
 * Highlighter icon: indian yellow when highlighted ("active selected"),
 * neutral otherwise. Visible only if highlighted or clickable. The click is
 * delegated to the container through {@link #onToggle(AjaxRequestTarget)}.
 */
public class HighlightPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final IModel<Boolean> active;
	private final boolean clickable;

	public HighlightPanel(String id, IModel<Boolean> active, boolean clickable) {
		super(id);
		this.active = active;
		this.clickable = clickable;
	}

	protected void onToggle(AjaxRequestTarget target) {
	}

	private boolean isActive() {
		return Boolean.TRUE.equals(active.getObject());
	}

	@Override
	protected void onConfigure() {
		super.onConfigure();
		setVisible(clickable || isActive());
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		AjaxLink<Void> link = new AjaxLink<Void>("link") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				if (clickable)
					HighlightPanel.this.onToggle(target);
			}
		};
		link.setEnabled(clickable);
		add(link);

		WebMarkupContainer icon = new WebMarkupContainer("icon");
		icon.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return "   fa-solid fa-highlighter " + (isActive() ? "active selected" : "text-secondary");
			}
		}));
		icon.add(new AttributeModifier("style", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isActive() ? UpVotePanel.ACTIVE_COLOR : null;
			}
		}));
		link.add(icon);
	}

	@Override
	public void onDetach() {
		super.onDetach();
		active.detach();
	}
}
