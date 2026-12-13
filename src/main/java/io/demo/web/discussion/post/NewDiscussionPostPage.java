package io.demo.web.discussion.post;

import java.util.List;
import java.util.Optional;

import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.form.Button;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.panel.FeedbackPanel;

import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.markdown.web.MarkdownEditorPanel;
import io.demo.markdown.web.MarkdownEditorSettings;
import io.demo.model.User;
import io.demo.service.ServiceLocator;
import io.wktui.nav.breadcrumb.BCElement;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.breadcrumb.HREFBCElement;

/**
 * Creates a new message (discussion). Mounted on /qi/newmessage. 
 * The optional "group" page parameter preselects the group.
 */
@AuthorizeInstantiation({ "ROLE_USER" })
@MountPath("/discussion/new")
public class NewDiscussionPostPage extends DiscussionMessagesBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(NewDiscussionPostPage.class.getName());

	private DiscussionGroup group;
	private String messageTitle;
	private final org.apache.wicket.model.IModel<String> markdown = Model.of("");

	private FeedbackPanel feedback;

	/** id of the discussion being edited, null when creating a new one */
	private String editId;

	public NewDiscussionPostPage() {
		this(new PageParameters());
	}

	public NewDiscussionPostPage(PageParameters parameters) {
		super(parameters);
	}

	public DiscussionGroup getGroup() {
		return group;
	}

	public void setGroup(DiscussionGroup group) {
		this.group = group;
	}

	public String getMessageTitle() {
		return messageTitle;
	}

	public void setMessageTitle(String title) {
		this.messageTitle = title;
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {
		return ouser.isPresent() && ouser.get().getRole() != null;
	}

	private boolean isEditing() {
		return editId != null;
	}

	@Override
	protected void fillBreadCrumb(BreadCrumb<Void> bc) {
		bc.addElement(new HREFBCElement("/discussion/queries", getLabel("messages")));
		bc.addElement(new BCElement(getLabel(getPageParameters().get("id").isEmpty() ? "new-message" : "edit-message")));
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		final String username = getSessionUser().map(User::getUsername).orElse(null);
		final String displayName = getSessionUser().map(User::getDisplayname).orElse(username);

		List<DiscussionGroup> groups = getDiscussionGroupsDataService().getUserGroups(username);

		// edit mode: only the author can edit, and only if there are no responses
		final String idParam = getPageParameters().get("id").toOptionalString();
		if (idParam != null) {
			Discussion existing = getDiscussionGroupsDataService().getDiscussion(idParam).orElse(null);
			boolean isAuthor = existing != null && existing.getAuthor() != null && username != null
					&& (username.equalsIgnoreCase(existing.getAuthor().getKbeeid())
							|| username.equalsIgnoreCase(existing.getAuthor().getDisplayName())
							|| (displayName != null && displayName.equalsIgnoreCase(existing.getAuthor().getDisplayName())));
			if (existing == null || !isAuthor || !existing.getResponses().isEmpty())
				throw new org.apache.wicket.RestartResponseException(DiscussionPostPage.class, new PageParameters().set("id", idParam));
			this.editId = idParam;
			this.group = existing.getGroup();
			this.messageTitle = existing.getTitle();
			this.markdown.setObject(existing.getMarkdown());
		}

		String groupParam = getPageParameters().get("group").toOptionalString();
		if (groupParam != null && !isEditing())
			groups.stream().filter(g -> groupParam.equals(g.getKbeeid())).findFirst().ifPresent(g -> this.group = g);

		add(new org.apache.wicket.markup.html.basic.Label("heading", getLabel(isEditing() ? "edit-message" : "new-message")));

		feedback = new FeedbackPanel("feedback");
		add(feedback);

		Form<Void> form = new Form<Void>("form");
		add(form);

		DropDownChoice<DiscussionGroup> groupChoice = new DropDownChoice<DiscussionGroup>("group", new PropertyModel<DiscussionGroup>(this, "group"), groups, new ChoiceRenderer<DiscussionGroup>("name", "kbeeid"));
		groupChoice.setRequired(true);
		groupChoice.setEnabled(!isEditing());
		groupChoice.setLabel(getLabel("group"));
		form.add(groupChoice);

		groupChoice.add( new org.apache.wicket.AttributeModifier("style", "font-style:15px;") );
		
		
		
		TextField<String> titleField = new TextField<String>("title", new PropertyModel<String>(this, "messageTitle"));
		titleField.setRequired(true);
		titleField.setLabel(getLabel("title"));
		form.add(titleField);

		MarkdownEditorPanel editor = new MarkdownEditorPanel("editor", markdown, MarkdownEditorSettings.defaults().setPlaceholder(getLabel("placeholder").getObject()));
		editor.setLabel(getLabel("body"));
		form.add(editor);

		form.add(new Button("save") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onSubmit() {
				String md = markdown.getObject();
				if (md == null || md.isBlank()) {
					error(NewDiscussionPostPage.this.getLabel("empty").getObject());
					return;
				}
				try {
					if (isEditing()) {
						Discussion u = getDiscussionGroupsDataService().updateDiscussion(editId, NewDiscussionPostPage.this.messageTitle.trim(), md);
						setResponsePage(DiscussionPostPage.class, new PageParameters().set("id", u.getKbeeid()));
						return;
					}
					DiscussionUser author = getDiscussionGroupsDataService().resolveUser(username, displayName);
					Discussion d = getDiscussionGroupsDataService().createDiscussion(NewDiscussionPostPage.this.group.getKbeeid(), NewDiscussionPostPage.this.messageTitle.trim(), md, author);
					setResponsePage(DiscussionPostPage.class, new PageParameters().set("id", d.getKbeeid()));
				} catch (Exception e) {
					logger.error(e);
					error(e.getMessage());
				}
			}

		});

		form.add(new Link<Void>("cancel") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				if (isEditing())
					setResponsePage(DiscussionPostPage.class, new PageParameters().set("id", editId));
				else
					setResponsePage(DiscussionGroupsHomePage.class);
			}
		});
	}

	//private static DiscussionDataService getAteneoDataService() {
	//	return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	//}

}
