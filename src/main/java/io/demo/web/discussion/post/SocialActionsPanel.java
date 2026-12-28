package io.demo.web.discussion.post;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;

import io.demo.model.social.entity.HighlightKind;
import io.demo.model.social.model.ContentSocialSummary;
import io.demo.model.social.service.ContentHighlightService;
import io.demo.model.social.service.ContentSocialService;
import io.demo.model.social.service.ContentUpvoteService;
import io.demo.service.ServiceLocator;
import wktui.base.BasePanel;

/**
 * Container of the {@link UpVotePanel} and {@link HighlightPanel} of a post or
 * response. It loads the social summary and performs the upvote/highlight
 * changes on click. The permission flags are computed by the page and enforced
 * again on every click.
 */
public class SocialActionsPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final String contentId;
	private final String userId;
	private final boolean canUpvote;
	private final boolean canHighlightAsAdmin;
	private final boolean canHighlightAsAuthor;

	boolean border=false;
	
	
	private final IModel<ContentSocialSummary> summary;

	private final boolean showViewers;
	private boolean viewersVisible = false;
	private WebMarkupContainer viewers;

	/** without the "ver" link */
	public SocialActionsPanel(String id, String contentId, String userId, boolean canUpvote, boolean canHighlightAsAdmin,
			boolean canHighlightAsAuthor, boolean isBorder) {
		this(id, contentId, userId, canUpvote, canHighlightAsAdmin, canHighlightAsAuthor, isBorder, false);
	}

	/** @param showViewers if true, a "ver" link shows/hides the list of users that starred the content */
	public SocialActionsPanel(String id, String contentId, String userId, boolean canUpvote, boolean canHighlightAsAdmin,
			boolean canHighlightAsAuthor, boolean isBorder, boolean showViewers) {
		super(id);
		this.showViewers = showViewers;
		this.contentId = contentId;
		this.userId = userId;
		this.canUpvote = canUpvote && userId != null;
		this.canHighlightAsAdmin = canHighlightAsAdmin && userId != null;
		this.canHighlightAsAuthor = canHighlightAsAuthor && userId != null;

		this.border=isBorder;
		
		setOutputMarkupId(true);

		this.summary = new LoadableDetachableModel<ContentSocialSummary>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected ContentSocialSummary load() {
				return getSocialService().getSummary(SocialActionsPanel.this.contentId, SocialActionsPanel.this.userId);
			}
		};
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new UpVotePanel("upvote", new LoadableDetachableModel<Long>() {
			private static final long serialVersionUID = 1L;

			
			
			@Override
			protected Long load() {
				return summary.getObject().getUpvoteCount();
			}
		}, new LoadableDetachableModel<Boolean>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected Boolean load() {
				return summary.getObject().isUpvotedByCurrentUser();
			}
		}, canUpvote) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isBorder() {
				return border;
			}
			
			@Override
			protected void onToggle(AjaxRequestTarget target) {
				if (!canUpvote)
					return;
				if (summary.getObject().isUpvotedByCurrentUser())
					getUpvoteService().removeUpvote(contentId, userId);
				else
					getUpvoteService().addUpvote(contentId, userId);
				summary.detach();
				target.add(SocialActionsPanel.this);
			}
		});

		
		/**
		add(new HighlightPanel("highlight", new LoadableDetachableModel<Boolean>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected Boolean load() {
				return summary.getObject().isHighlightedByAdmin() || summary.getObject().isHighlightedByAuthor();
			}
		}, canHighlightAsAdmin || canHighlightAsAuthor) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onToggle(AjaxRequestTarget target) {
				toggleHighlight();
				summary.detach();
				target.add(SocialActionsPanel.this);
			}
		});
**/
		
		WebMarkupContainer wrapper = new WebMarkupContainer("viewersLinkWrapper");
		wrapper.setVisible(showViewers);
		add(wrapper);

	

		wrapper.add(new AjaxLink<Void>("viewersLink") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				viewersVisible = !viewersVisible;
				if (viewersVisible) {
					// lazy: the panel is created the first time (re-created to refresh the list)
					viewers.replace(new StarredByPanel("list", contentId, summary.getObject().getUpvoteCount()));
				}
				target.add(viewers);
			}
		}.add(new AttributeModifier("class", "small ps-1 mb-0")));

	
		
		
		
		
		
		
		
		
		viewers = new WebMarkupContainer("viewers") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return viewersVisible;
			}
		};
		viewers.setOutputMarkupPlaceholderTag(true);
		
		viewers.add(new WebMarkupContainer("list").setVisible(false));
		add(viewers);
		
		
		
		
		
	}

	/** removes the highlights the user may control, or adds one if there is none */
	private void toggleHighlight() {
		List<HighlightKind> allowed = new ArrayList<>();
		if (canHighlightAsAdmin)
			allowed.add(HighlightKind.ADMIN);
		if (canHighlightAsAuthor)
			allowed.add(HighlightKind.POST_AUTHOR);
		if (allowed.isEmpty())
			return;

		boolean any = allowed.stream().anyMatch(this::isHighlighted);
		if (any)
			allowed.stream().filter(this::isHighlighted).forEach(k -> getHighlightService().removeHighlight(contentId, k));
		else
			getHighlightService().highlight(contentId, allowed.get(0), userId);
	}

	private boolean isHighlighted(HighlightKind kind) {
		ContentSocialSummary s = summary.getObject();
		return kind == HighlightKind.ADMIN ? s.isHighlightedByAdmin() : s.isHighlightedByAuthor();
	}

	@Override
	public void onDetach() {
		super.onDetach();
		summary.detach();
	}

	private static ContentSocialService getSocialService() {
		return (ContentSocialService) ServiceLocator.getInstance().getBean(ContentSocialService.class);
	}

	private static ContentUpvoteService getUpvoteService() {
		return (ContentUpvoteService) ServiceLocator.getInstance().getBean(ContentUpvoteService.class);
	}

	private static ContentHighlightService getHighlightService() {
		return (ContentHighlightService) ServiceLocator.getInstance().getBean(ContentHighlightService.class);
	}
}
