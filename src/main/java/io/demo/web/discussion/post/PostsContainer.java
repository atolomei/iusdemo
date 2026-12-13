package io.demo.web.discussion.post;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionStatus;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.social.model.ContentSocialSummary;
import io.demo.model.social.service.ContentHighlightService;
import io.demo.model.social.service.ContentSocialService;
import io.demo.service.ServiceLocator;
import io.demo.web.panel.DemoModelPanel;
import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;
import wktui.base.BasePanel;

/**
 * Right panel of the {@link DiscussionGroupsHomePage}: toolbar (search, sort
 * by, status, create) and the list of messages of the selected group (or of all
 * the groups of the user).
 */
public class PostsContainer extends DemoModelPanel<Void> {

	private static final long serialVersionUID = 1L;

	public enum Sort {
		LATEST_ACTIVITY, DATE_CREATED, MOST_RESPONSES, MOST_VOTES
	}

	public enum StatusFilter {
		ALL, OPEN, CLOSED
	}

	public enum MyContent {
		ALL, MY_POSTS, MY_RESPONSES, MY_STARRED

		// , MY_FOLLOWED
	}

	private final List<String> userGroupIds;
	private String groupId;

	private String search;
	private Sort sort = Sort.LATEST_ACTIVITY;
	private StatusFilter status = StatusFilter.ALL;

	private MyContent myContent = MyContent.ALL;

	private final List<IModel<Discussion>> items = new ArrayList<IModel<Discussion>>();

	/** social data of the listed discussions, loaded in one batch */
	private final java.util.HashMap<String, Long> upvoteCounts = new java.util.HashMap<>();
	private final java.util.HashSet<String> upvotedByUser = new java.util.HashSet<>();
	private final java.util.HashSet<String> highlighted = new java.util.HashSet<>();
	private String userId;
	private ListPanel<Discussion> listPanel;

	/**
	 * @param userGroupIds ids of the groups of the user (used for "All")
	 * @param groupId      selected group, null for "All"
	 */
	public PostsContainer(String id, List<String> userGroupIds, String groupId) {
		super(id, null);
		this.userGroupIds = new ArrayList<String>(userGroupIds);
		this.groupId = groupId;
		setOutputMarkupId(true);
	}

	public String getSearch() {
		return search;
	}

	public void setSearch(String search) {
		this.search = search;
	}

	public Sort getSort() {
		return sort;
	}

	public void setSort(Sort sort) {
		this.sort = sort;
	}

	public StatusFilter getStatus() {
		return status;
	}

	public void setStatus(StatusFilter status) {
		this.status = status;
	}

	/** shows the messages of the group (null -> all) */
	public void setGroup(String groupId) {
		this.groupId = groupId;
		reload();
	}

	public MyContent getMyContent() {
		return myContent;
	}

	public void setMyContent(MyContent myContent) {
		this.myContent = myContent;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		reload();

		Form<Void> form = new Form<Void>("form");
		add(form);

		TextField<String> searchField = new TextField<String>("search", new PropertyModel<String>(this, "search"));
		form.add(searchField);

		DropDownChoice<Sort> sortChoice = new DropDownChoice<Sort>("sort", new PropertyModel<Sort>(this, "sort"), List.of(Sort.values()), new ChoiceRenderer<Sort>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Object getDisplayValue(Sort object) {
				return PostsContainer.this.getString("sort-" + object.name());
			}
		});
		sortChoice.setNullValid(false);
		sortChoice.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				refresh(target);
			}
		});
		form.add(sortChoice);

		DropDownChoice<MyContent> myContent = new DropDownChoice<MyContent>("mycontent", new PropertyModel<MyContent>(this, "myContent"), List.of(MyContent.values()), new ChoiceRenderer<MyContent>() {
			@Override
			public Object getDisplayValue(MyContent object) {
				return PostsContainer.this.getString("mycontent-" + object.name());
			}
		});
		myContent.setNullValid(false);
		myContent.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				refresh(target);
			}
		});
		form.add(myContent);

		DropDownChoice<StatusFilter> statusChoice = new DropDownChoice<StatusFilter>("status", new PropertyModel<StatusFilter>(this, "status"), List.of(StatusFilter.values()), new ChoiceRenderer<StatusFilter>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Object getDisplayValue(StatusFilter object) {
				return PostsContainer.this.getString("status-" + object.name());
			}
		});
		statusChoice.setNullValid(false);
		statusChoice.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				refresh(target);
			}
		});
		form.add(statusChoice);

		AjaxButton searchButton = new AjaxButton("searchButton", form) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				refresh(target);
			}
		};
		form.add(searchButton);
		form.setDefaultButton(searchButton);

		form.add(new Link<Void>("create") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				PageParameters p = new PageParameters();
				if (PostsContainer.this.groupId != null)
					p.set("group", PostsContainer.this.groupId);
				setResponsePage(NewDiscussionPostPage.class, p);
			}
		});

		this.listPanel = new ListPanel<Discussion>("list") {
			private static final long serialVersionUID = 1L;

			@Override
			public List<IModel<Discussion>> getItems() {
				return PostsContainer.this.items;
			}

			@Override
			public IModel<String> getItemLabel(IModel<Discussion> model) {
				return Model.of(model.getObject().getTitle() != null ? model.getObject().getTitle() : "");
			}

			@Override
			protected Panel getListItemPanel(IModel<Discussion> model, ListPanelMode mode) {
				String kid = model.getObject().getKbeeid();
				Long c = upvoteCounts.get(kid);
				return new DiscussionListItemPanel("row-element", model, c != null ? c : model.getObject().getUpvotes(), upvotedByUser.contains(kid), highlighted.contains(kid));
			}

			@Override
			protected WebMarkupContainer getListItemExpandedPanel(IModel<Discussion> model, ListPanelMode mode) {
				return new wktui.base.InvisiblePanel("expanded-panel");
			}
		};
		this.listPanel.setHasExpander(false);
		this.listPanel.setLiveSearch(false);
		this.listPanel.setSettings(false);
		add(this.listPanel);
	}

	/** reloads the list and re-renders it */
	public void refresh(AjaxRequestTarget target) {
		reload();
		target.add(this.listPanel);
	}

	/** reloads the list from the service applying search, status and sort */
	protected void reload() {

		List<String> ids = (groupId == null) ? userGroupIds : List.of(groupId);

		List<Discussion> list = new ArrayList<Discussion>(getDiscussionDataService().getDiscussions(ids));

		if (search != null && !search.isBlank()) {
			final String s = search.trim().toLowerCase(Locale.ROOT);
			list.removeIf(d -> d.getTitle() == null || !d.getTitle().toLowerCase(Locale.ROOT).contains(s));
		}

		if (status == StatusFilter.OPEN)
			list.removeIf(d -> d.getStatus() != DiscussionStatus.OPEN);
		else if (status == StatusFilter.CLOSED)
			list.removeIf(d -> d.getStatus() != DiscussionStatus.CLOSED);

		if (this.myContent != MyContent.ALL)
			applyMyContent(list);

		Comparator<Discussion> c;

		switch (sort) {
		case DATE_CREATED:
			c = Comparator.comparing(Discussion::getCreatedAt, Comparator.nullsFirst(Comparator.naturalOrder())).reversed();
			break;
		case MOST_RESPONSES:
			c = Comparator.comparingInt(Discussion::getResponseCount).reversed();
			break;
		case MOST_VOTES:
			c = Comparator.comparingInt(Discussion::getUpvotes).reversed();
			break;
		case LATEST_ACTIVITY:
		default:
			c = Comparator.comparing(Discussion::getLastActivityAt, Comparator.nullsFirst(Comparator.naturalOrder())).reversed();
			break;
		}
		list.sort(c);

		items.clear();
		list.forEach(d -> items.add(Model.of(d)));

		loadSocial(list);
	}

	/** KBEE id of the session user (used for the "upvoted by me" state) */
	public void setUserId(String userId) {
		this.userId = userId;
	}

	/**
	 * Keeps only the discussions related to the session user: MY_POSTS: created by
	 * the user; MY_RESPONSES: with at least one response of the user; MY_STARRED:
	 * the discussion or one of its responses was starred (highlighted) by the user.
	 */
	private void applyMyContent(List<Discussion> list) {

		if (this.userId == null || this.userId.isBlank()) {
			list.clear();
			return;
		}

		switch (this.myContent) {
		case MY_POSTS:
			list.removeIf(d -> d.getAuthor() == null || !this.userId.equals(d.getAuthor().getKbeeid()));
			break;

		case MY_RESPONSES: {
			java.util.Set<String> ids = getDiscussionDataService().getDiscussionIdsWithResponsesBy(this.userId);
			list.removeIf(d -> !ids.contains(d.getKbeeid()));
			break;
		}

		case MY_STARRED: {
			java.util.Set<String> ids = getDiscussionDataService().getDiscussionIdsOfContents(getContentUpvoteService().findContentIdsByUser(this.userId));
			list.removeIf(d -> !ids.contains(d.getKbeeid()));
			break;
		}

		/**
		case MY_STARRED: {
			java.util.Set<String> ids = getDiscussionDataService().getDiscussionIdsOfContents(getContentHighlightService().getHighlightedContentIds(this.userId));
			list.removeIf(d -> !ids.contains(d.getKbeeid()));
			break;
		}**/
		

		default:
			break;
		}
	}

	/** one batched call for all the listed discussions */
	private void loadSocial(List<Discussion> list) {
		upvoteCounts.clear();
		upvotedByUser.clear();
		highlighted.clear();
		if (list.isEmpty())
			return;
		try {
			List<String> ids = list.stream().map(Discussion::getKbeeid).filter(java.util.Objects::nonNull).toList();
			ContentSocialService social = (ContentSocialService) ServiceLocator.getInstance().getBean(ContentSocialService.class);
			for (ContentSocialSummary s : social.getSummaries(ids, userId).values()) {
				upvoteCounts.put(s.getContentId(), s.getUpvoteCount());
				if (s.isUpvotedByCurrentUser())
					upvotedByUser.add(s.getContentId());
				if (s.isHighlightedByAdmin() || s.isHighlightedByAuthor())
					highlighted.add(s.getContentId());
			}
		} catch (Exception e) {
			// social data not available: the list falls back to the discussion data
			upvoteCounts.clear();
		}
	}

	
}
