package io.demo.web.discussion.post;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import wktui.base.BasePanel;

/**
 * Star icon and number of votes. Indian yellow when the session user upvoted
 * the content ("active selected"), neutral otherwise. Clickable only if
 * {@code clickable}; the click is delegated to the container through
 * {@link #onToggle(AjaxRequestTarget)}.
 */
public class UpVotePanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	/** indian yellow */
	static final String ACTIVE_COLOR = "color: #E3A857;";

	private final IModel<Long> count;
	private final IModel<Boolean> active;
	private final boolean clickable;

	public UpVotePanel(String id, IModel<Long> count, IModel<Boolean> active, boolean clickable) {
		super(id);
		this.count = count;
		this.active = active;
		this.clickable = clickable;
	}

	/** called when the user clicks (only if clickable); the container does the work */
	protected void onToggle(AjaxRequestTarget target) {
	}

	private boolean isActive() {
		return Boolean.TRUE.equals(active.getObject());
	}

	
	public boolean isBorder() {
		return false;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		AjaxLink<Void> link = new AjaxLink<Void>("link") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				if (clickable)
					UpVotePanel.this.onToggle(target);
			}
		};
		link.setEnabled(clickable);
		add(link);

		
		link.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;
		// 
			
			@Override
			public String getObject() {
				return " text-dark upvote-panel text-decoration-none d-inline-flex align-items-center gap-1  pt-1 ps-2 pe-2 pb-1 " + (isBorder() ? " border rounded " : "");
			}
		}));
		WebMarkupContainer icon = new WebMarkupContainer("icon");
		icon.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isActive() ? "fa-solid fa-star active selected  " : "  fa-regular fa-star text-secondary";
			}
		}));
		icon.add(new AttributeModifier("style", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isActive() ? ACTIVE_COLOR : null;
			}
		}));
		link.add(icon);

		link.add(new Label("count", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				Long c = count.getObject();
				return String.valueOf(c == null ? 0 : c);
			}
		}));
	}

	@Override
	public void onDetach() {
		super.onDetach();
		count.detach();
		active.detach();
	}
}
