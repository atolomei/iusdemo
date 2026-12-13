package io.demo.web.discussion.post;

import java.time.format.DateTimeFormatter;
import java.util.Optional;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.Logger;
import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionStatus;
import io.demo.model.User;
import io.demo.service.BaseService;
import io.demo.service.DTFormatter;
import io.demo.web.panel.DemoModelPanel;
import wktui.base.ModelPanel;

/**
 * Item of the list of messages (discussions).
 *
 * Left: upvotes, title, subtitle (created by, date). Right: messages icon and
 * total number of responses. The title opens the {@link DiscussionPostPage}.
 */
public class DiscussionListItemPanel extends DemoModelPanel<Discussion> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionListItemPanel.class.getName());

	// private static final DateTimeFormatter FORMAT =
	// DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

	private final long upvotes;
	private final boolean upvoted;
	private final boolean highlighted;

	public DiscussionListItemPanel(String id, IModel<Discussion> model) {
		this(id, model, model.getObject().getUpvotes(), false, false);
	}

	/**
	 * social data is loaded in batch by the container; both panels are read-only
	 * here
	 */
	public DiscussionListItemPanel(String id, IModel<Discussion> model, long upvotes, boolean upvoted, boolean highlighted) {
		super(id, model);
		this.upvotes = upvotes;
		this.upvoted = upvoted;
		this.highlighted = highlighted;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		Discussion d = getModel().getObject();

		add(new UpVotePanel("upvote", Model.of(upvotes), Model.of(upvoted), false));
		add(new HighlightPanel("highlight", Model.of(highlighted), false));

		Link<Void> link = new Link<Void>("title-link") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				DiscussionListItemPanel.this.onClick();
			}
		};
		link.add(new Label("title", Model.of(d.getTitle() != null ? d.getTitle() : "")));
		add(link);

		WebMarkupContainer status = new WebMarkupContainer("status");

		status.add(new AttributeModifier("title", d.getStatus() == DiscussionStatus.CLOSED ? "Cerrado" : "Abierto"));
		status.add(new AttributeModifier("class", d.getStatus() == DiscussionStatus.CLOSED ? "ms-1 me-1 fa-solid fa-square color-closed small" : "ms-1 me-1  fa-solid fa-square  color-open"));

		status.setVisible(d.getStatus() == DiscussionStatus.CLOSED);

		// Label status = new Label("status", getLabel(d.getStatus() ==
		// DiscussionStatus.CLOSED ? "[C]" : ""));

		// status.add(new AttributeModifier("class", d.getStatus() ==
		// DiscussionStatus.CLOSED ? "badge text-bg-secondary ms-2" : "badge
		// text-bg-success ms-2"));
		add(status);

		add(new Label("subtitle", Model.of(getSubtitle(d))));

		add(new Label("messages", Model.of(String.valueOf(d.getResponseCount()))));
	}

	protected String getSubtitle(Discussion d) {
		StringBuilder sb = new StringBuilder();

		try {

			if (d.getAuthor() != null && d.getAuthor().getDisplayName() != null)
				sb.append(d.getAuthor().getDisplayName());

			sb.append(" - ");

			String gm = getModel().getObject().getGroup().getName();
			sb.append(gm);

			if (d.getCreatedAt() != null) {
				if (sb.length() > 0)
					sb.append(" - ");

				Optional<User> su = getSessionUser();
				String ts = super.getDateTimeService().format(d.getCreatedAt(), su.map(User::getZoneId).orElse(null), su.map(User::getLocale).orElse(null), DTFormatter.Day_of_week_day_of_year_hh_mm);
				sb.append(ts);
			}

		} catch (Exception e) {
			logger.error(e);
			sb.append(e.getClass().getSimpleName() + ": " + e.getMessage());
		}

		return sb.toString();
	}

	protected void onClick() {
		setResponsePage(DiscussionPostPage.class, new PageParameters().set("id", getModel().getObject().getKbeeid()));
	}
}
