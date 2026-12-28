package io.demo.web.discussion.post;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.FeedbackPanel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.Logger;
import io.demo.discussion.model.DiscussionResponse;
import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.markdown.web.MarkdownEditorPanel;
import io.demo.markdown.web.MarkdownEditorSettings;
import io.demo.service.ServiceLocator;
import wktui.base.BasePanel;

/**
 * Panel with the Markdown editor to add a {@link DiscussionResponse} to a
 * discussion.
 */
public abstract class DiscussionResponseEditorPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionResponseEditorPanel.class.getName());

	private final String discussionId;
	private final IModel<String> markdown = Model.of("");

	private final String username;
private final String displayName;

	private MarkdownEditorPanel editor;
	private FeedbackPanel feedback;

	public DiscussionResponseEditorPanel(String id, String discussionId, String username, String displayName) {
		super(id);
		this.discussionId = discussionId;
		this.username = username;
this.displayName = displayName;
		setOutputMarkupId(true);
	}

	/** called after the response was saved */
	protected abstract void onSaved(DiscussionResponse response, AjaxRequestTarget target);

	/** called when the user cancels */
	protected abstract void onCancel(AjaxRequestTarget target);

	@Override
	public void onInitialize() {
		super.onInitialize();

		feedback = new FeedbackPanel("feedback");
		feedback.setOutputMarkupId(true);
		add(feedback);

		Form<Void> form = new Form<Void>("form");
		add(form);

		editor = new MarkdownEditorPanel("editor", markdown, MarkdownEditorSettings.defaults().setPlaceholder(getLabel("placeholder").getObject()));
		editor.setLabel(getLabel("response"));
		form.add(editor);

		form.add(new AjaxButton("save", form) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				DiscussionResponseEditorPanel.this.onSave(target);
			}

			@Override
			protected void onError(AjaxRequestTarget target) {
				target.add(feedback);
			}
		});

		form.add(new AjaxLink<Void>("cancel") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editor.setMarkdown(target, "");
				DiscussionResponseEditorPanel.this.onCancel(target);
			}
		});
	}

	protected void onSave(AjaxRequestTarget target) {

		String md = markdown.getObject();

		if (md == null || md.isBlank()) {
			error(getLabel("empty").getObject());
			target.add(feedback);
			return;
		}

		try {
			DiscussionUser author = getDiscussionDataService().resolveUser(username, displayName);

			DiscussionResponse r = getDiscussionDataService().addResponse(discussionId, md, author);

			editor.setMarkdown(target, "");
			target.add(feedback);
			onSaved(r, target);

		} catch (Exception e) {
			logger.error(e);
			error(e.getMessage());
			target.add(feedback);
		}
	}

	private DiscussionDataService getDiscussionDataService() {
		return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	}
}
