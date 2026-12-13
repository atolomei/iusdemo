package io.demo.web.discussion.post;

import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.model.Role;
import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionResponse;
import io.demo.discussion.model.DiscussionStatus;
import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.markdown.web.MarkdownEditorPanel;
import io.demo.markdown.web.MarkdownEditorSettings;
import io.demo.model.User;
import io.demo.service.DTFormatter;
import io.demo.service.DateTimeService;
import io.demo.service.ServiceLocator;
import io.wktui.nav.breadcrumb.BCElement;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.breadcrumb.HREFBCElement;

/**
 * Displays a discussion, its responses and a panel to add a response. Mounted
 * on /qi/message/${id}.
 */
@AuthorizeInstantiation({ "ROLE_USER" })
@MountPath("/discussion/query/${id}")
public class DiscussionPostPage extends DiscussionMessagesBasePage {

	private static final long serialVersionUID = 1L;

	// private static final DateTimeFormatter FORMAT =
	// DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	/** TODO: temporary, disable to enforce group membership */
	private static final boolean TEMP_ALL_USERS_ARE_MEMBERS = true;

	private final String discussionId;

	private final IModel<Discussion> discussionModel;
	private final IModel<List<DiscussionResponse>> responsesModel;

	private boolean editing = false;

	private WebMarkupContainer responsesListContainer;

	private WebMarkupContainer responsesContainer;
	private WebMarkupContainer actionsContainer;
	private AjaxLink<Void> addResponse;
	private DiscussionResponseEditorPanel editor;

	public DiscussionPostPage(PageParameters parameters) {
		super(parameters);

		this.discussionId = parameters.get("id").toOptionalString();

		this.discussionModel = new LoadableDetachableModel<Discussion>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected Discussion load() {
				return getDiscussionGroupsDataService().getDiscussion(discussionId).orElse(null);
			}
		};

		this.responsesModel = new LoadableDetachableModel<List<DiscussionResponse>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<DiscussionResponse> load() {
				return getDiscussionGroupsDataService().getResponses(discussionId);
			}
		};
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {
		return ouser.isPresent() && ouser.get().getRole() != null;
	}

	@Override
	protected void fillBreadCrumb(BreadCrumb<Void> bc) {
		bc.addElement(new HREFBCElement("/discussion/queries", getLabel("messages")));
		Discussion d = getReadableDiscussion();
		bc.addElement(new BCElement(d != null && d.getTitle() != null ? Model.of(d.getTitle()) : getLabel("message")));
	}

	private DiscussionPostStatusPanel statusPanel;

	@Override
	public void onInitialize() {
		super.onInitialize();

		Discussion discussion = getReadableDiscussion();

		WebMarkupContainer discussionContainer = new WebMarkupContainer("discussionContainer");
		discussionContainer.setVisible(discussion != null);
		add(discussionContainer);

		add(new Label("notFound", getLabel("not-found")).setVisible(discussion == null));

		if (discussion == null) {
			discussionContainer.add(new Label("title"), new Label("subtitle"), new WebMarkupContainer("status"), new WebMarkupContainer("body"), new WebMarkupContainer("postSocial"));
			discussionContainer.add(new WebMarkupContainer("editContainer"));
			discussionContainer.add(new WebMarkupContainer("responsesContainer"), new WebMarkupContainer("actionsContainer"));
			return;
		}

		discussionContainer.add(new Label("title", Model.of(discussion.getTitle() != null ? discussion.getTitle() : "")));

		// status: admins and the author can close / reopen
		final boolean canChangeStatus = isAdmin(discussion) || isAuthor(discussion);
		statusPanel = new DiscussionPostStatusPanel("status", new LoadableDetachableModel<DiscussionStatus>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected DiscussionStatus load() {
				Discussion d = discussionModel.getObject();
				return d == null ? DiscussionStatus.OPEN : d.getStatus();
			}
		}, canChangeStatus) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onToggle(AjaxRequestTarget target) {
				Discussion d = getReadableDiscussion();
				if (d == null || !(isAdmin(d) || isAuthor(d)))
					return;
				getDiscussionGroupsDataService().setDiscussionStatus(discussionId, d.getStatus() == DiscussionStatus.CLOSED ? DiscussionStatus.OPEN : DiscussionStatus.CLOSED);
				discussionModel.detach();
				target.add(statusPanel);
				target.add(actionsContainer);
			}
		};
		discussionContainer.add(statusPanel);

		discussionContainer.add(new Label("subtitle", Model.of(getSubtitle(discussion))));

		discussionContainer.add(readOnlyEditor("body", discussion.getMarkdown(), null));

		// social: upvote for every reader; highlight for admins only (post)
		final String userKbeeId = getUserKbeeId();
		final boolean admin = isAdmin(discussion);
		final boolean postAuthor = isAuthor(discussion);
		discussionContainer.add(new SocialActionsPanel("postSocial", discussion.getKbeeid(), userKbeeId, userKbeeId != null, admin, false, true, true));

		// edit: only the author, only while there are no responses
		WebMarkupContainer editContainer = new WebMarkupContainer("editContainer");
		editContainer.setVisible(isAuthor(discussion) && responsesModel.getObject().isEmpty());
		editContainer.add(new org.apache.wicket.markup.html.link.Link<Void>("edit") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				setResponsePage(NewDiscussionPostPage.class, new PageParameters().set("id", discussionId));
			}
		});
		discussionContainer.add(editContainer);

		// responses
		responsesContainer = new WebMarkupContainer("responsesContainer");
		responsesContainer.setOutputMarkupId(true);
		discussionContainer.add(responsesContainer);

		responsesContainer.add(new Label("responsesTitle", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				return getLabel("responses").getObject();
			}
		}));

		responsesContainer.add(new Label("responsesTitleTotal", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				return "(" + responsesModel.getObject().size() + ")";
			}
		}));

		responsesListContainer = new WebMarkupContainer("responsesListContainer") {
			public boolean isVisible() {
				return responsesModel.getObject().size() > 0;
			}
		};

		responsesContainer.add(responsesListContainer);

		responsesListContainer.add(new ListView<DiscussionResponse>("responses", responsesModel) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<DiscussionResponse> item) {
				DiscussionResponse r = item.getModelObject();
				Optional<User> su = getSessionUser();
				String who = r.getAuthor() != null && r.getAuthor().getDisplayName() != null ? r.getAuthor().getDisplayName() : "";
				
				

				Locale locale =  su.map(User::getLocale).orElse(Locale.getDefault());
				ZoneId zi = ZoneId.of(su.map(User::getZoneId).orElse(ZoneId.systemDefault().getId() ));
				ZonedDateTime zdate = r.getCreatedAt() == null ? null : r.getCreatedAt().atZoneSameInstant(zi);
				
				
				String elapsed=getDateTimeService().timeElapsed(zdate, zi, locale, DateTimeService.DATE_COLlOQUIAL_AGO, null);
			
			//	String ts = r.getCreatedAt() == null ? "" : (getDateTimeService().format(r.getCreatedAt(), su.map(User::getZoneId).orElse(null), su.map(User::getLocale).orElse(null), DTFormatter.Day_of_week_day_of_year_hh_mm) +
			//		" ( + " +	elapsed + " ) ");
				
			
				String ts=elapsed;
				
				
				String header = who.isEmpty() ? ts : (ts.isEmpty() ? who : who + " - " + ts);
				item.add(readOnlyEditor("body", r.getMarkdown(), header.isEmpty() ? " " : header));
				item.add(new SocialActionsPanel("social", r.getKbeeid(), userKbeeId, userKbeeId != null, admin, postAuthor, true, true));
			}
		});

		// add response
		actionsContainer = new WebMarkupContainer("actionsContainer") {
			public boolean isVisible() {
				Discussion d = getReadableDiscussion();
				return d != null && d.getStatus() != DiscussionStatus.CLOSED;
			}
		};

		actionsContainer.setOutputMarkupPlaceholderTag(true);
		discussionContainer.add(actionsContainer);

		addResponse = new AjaxLink<Void>("addResponse") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editing = true;
				updateActions();
				target.add(actionsContainer);
			}
		};
		actionsContainer.add(addResponse);

		String username = getSessionUser().map(User::getUsername).orElse(null);
		String displayName = getSessionUser().map(User::getDisplayname).orElse(username);

		editor = new DiscussionResponseEditorPanel("editor", discussionId, username, displayName) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSaved(DiscussionResponse response, AjaxRequestTarget target) {
				editing = false;
				updateActions();
				target.add(actionsContainer);
				target.add(responsesContainer);
			}

			@Override
			protected void onCancel(AjaxRequestTarget target) {
				editing = false;
				updateActions();
				target.add(actionsContainer);
			}
		};
		actionsContainer.add(editor);

		updateActions();
	}

	private void updateActions() {
		addResponse.setVisible(!editing);
		editor.setVisible(editing);
	}

	private boolean isAuthor(Discussion d) {
		Optional<User> su = getSessionUser();
		if (d == null || d.getAuthor() == null || su.isEmpty())
			return false;
		if (sameUser(d.getAuthor(), getUserKbeeId()))
			return true;
		String username = su.get().getUsername();
		String displayName = su.get().getDisplayname();
		return (username != null && (username.equalsIgnoreCase(d.getAuthor().getKbeeid()) || username.equalsIgnoreCase(d.getAuthor().getDisplayName())))
				|| (displayName != null && displayName.equalsIgnoreCase(d.getAuthor().getDisplayName()));
	}

	/**
	 * KBEE id of the session user. Until user management moves to the server every
	 * session user gets one: the id of the matching Ateneo user, or a local one
	 * derived from the username.
	 */
	private String getUserKbeeId() {
		Optional<User> su = getSessionUser();
		if (su.isEmpty() || su.get().getUsername() == null)
			return null;
		String username = su.get().getUsername();
		DiscussionUser u = getDiscussionGroupsDataService().resolveUser(username, su.get().getDisplayname());
		if (u != null && u.getKbeeid() != null && !u.getKbeeid().isBlank())
			return u.getKbeeid();
		return "local-" + username.toLowerCase();
	}

	private boolean sameUser(DiscussionUser u, String kbeeId) {
		Optional<User> su = getSessionUser();
		if (u == null || su.isEmpty())
			return false;
		String username = su.get().getUsername();
		String displayName = su.get().getDisplayname();
		return (kbeeId != null && kbeeId.equalsIgnoreCase(u.getKbeeid())) || (username != null && (username.equalsIgnoreCase(u.getKbeeid()) || username.equalsIgnoreCase(u.getDisplayName())))
				|| (displayName != null && displayName.equalsIgnoreCase(u.getDisplayName()));
	}

	private boolean isAppAdmin() {
		return getSessionUser().map(User::getRole).map(r -> r == Role.ADMIN || r == Role.SYSADMIN).orElse(false);
	}

	/** application admin or administrator of the discussion group */
	private boolean isAdmin(Discussion d) {
		if (isAppAdmin())
			return true;
		DiscussionGroup g = loadGroup(d);
		String kid = getUserKbeeId();
		return g != null && g.getAdministrators().stream().anyMatch(u -> sameUser(u, kid));
	}

	/**
	 * read access: application admin, or member / administrator of the discussion
	 * group
	 */
	private boolean canRead(Discussion d) {
		if (d == null)
			return false;
		if (isAppAdmin())
			return true;
		DiscussionGroup g = loadGroup(d);
		String kid = getUserKbeeId();
		return g != null && (g.getMembers().stream().anyMatch(u -> sameUser(u, kid)) || g.getAdministrators().stream().anyMatch(u -> sameUser(u, kid)));
	}

	private DiscussionGroup loadGroup(Discussion d) {
		if (d == null || d.getGroup() == null || d.getGroup().getKbeeid() == null)
			return null;
		return getDiscussionGroupsDataService().getDiscussionGroup(d.getGroup().getKbeeid()).orElse(null);
	}

	/** the discussion, or null if it does not exist or the user can not read it */
	private Discussion getReadableDiscussion() {
		Discussion d = discussionModel.getObject();
		return canRead(d) ? d : null;
	}

	/**
	 * visual mode only (no Visual/Markdown switch); the optional header replaces
	 * the switch
	 */
	private MarkdownEditorPanel readOnlyEditor(String id, String markdown, String header) {
		return new MarkdownEditorPanel(id, Model.of(markdown != null ? markdown : ""), MarkdownEditorSettings.defaults().setReadOnly(true).setToolbar(false).setModeToolbar(false).setHeader(header));
	}

	private String getSubtitle(Discussion d) {
		StringBuilder sb = new StringBuilder();
		if (d.getAuthor() != null && d.getAuthor().getDisplayName() != null)
			sb.append(d.getAuthor().getDisplayName());
		if (d.getCreatedAt() != null) {
			if (sb.length() > 0)
				sb.append(" - ");

			Optional<User> su = getSessionUser();
			String ts = super.getDateTimeService().format(d.getCreatedAt(), su.map(User::getZoneId).orElse(null), su.map(User::getLocale).orElse(null), DTFormatter.Day_of_week_day_of_year_hh_mm);
			sb.append(ts);

		}
		if (d.getGroup() != null && d.getGroup().getName() != null)
			sb.append(" - ").append(d.getGroup().getName());
		return sb.toString();
	}

	@Override
	public void onDetach() {
		super.onDetach();
		discussionModel.detach();
		responsesModel.detach();
	}

}
