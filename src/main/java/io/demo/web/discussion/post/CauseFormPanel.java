package io.demo.web.discussion.post;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextArea;
import org.apache.wicket.model.Model;

import wktui.base.BasePanel;

/**
 * Inline form to enter a cause (report, duplicate, not appropriate).
 * The container implements {@link #onSend} and {@link #onCancel}.
 */
public abstract class CauseFormPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final String title;
	private final Model<String> cause = Model.of("");
	private boolean invalid = false;

	public CauseFormPanel(String id, String title) {
		super(id);
		this.title = title;
		setOutputMarkupId(true);
	}

	protected abstract void onSend(String cause, AjaxRequestTarget target);

	protected abstract void onCancel(AjaxRequestTarget target);

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new Label("title", title));

		Form<Void> form = new Form<Void>("form");
		add(form);

		TextArea<String> text = new TextArea<String>("cause", cause);
		text.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return invalid ? "form-control mb-2 is-invalid" : "form-control mb-2";
			}
		}));
		form.add(text);

		form.add(new AjaxButton("send", form) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				String c = cause.getObject();
				if (c == null || c.isBlank()) {
					invalid = true;
					target.add(CauseFormPanel.this);
					return;
				}
				invalid = false;
				onSend(c.trim(), target);
			}
		});

		form.add(new AjaxLink<Void>("cancel") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				onCancel(target);
			}
		});
	}
}
