package io.demo.web.discussion.post;

import java.util.ArrayList;
import java.util.List;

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
import io.demo.discussion.service.DiscussionQuery;
import io.demo.discussion.service.DiscussionQuery.MyContent;
import io.demo.discussion.service.DiscussionQuery.Sort;
import io.demo.discussion.service.DiscussionQuery.StatusFilter;
import io.demo.model.social.model.ContentSocialSummary;
import io.demo.model.social.service.ContentSocialService;
import io.demo.service.ServiceLocator;
import io.demo.web.panel.DemoModelPanel;
import io.wktui.struct.list.ListPanelMode;
import io.wktui.struct.list.PagedDataSource;
import io.wktui.struct.list.PagedListPanel;

/**
 * Right panel of the {@link DiscussionGroupsHomePage}: toolbar (search, sort
 * by, status, create) and the list of messages of the selected group (or of all
 * the groups of the user). The list is server-side paginated: search, filters
 * and sort are applied by the data service and only the current page is loaded.
 */
public class PostsContainer extends DemoModelPanel<Void> {

	private static final long serialVersionUID = 1L;

	private final List<String> userGroupIds;
	private String groupId;

	private String search;
	private Sort sort = Sort.LATEST_ACTIVITY;
	private StatusFilter status = StatusFilter.ALL;

	private MyContent myContent = MyContent.ALL;

	/** social data of the listed (current page) discussions, loaded in one batch */
	private final java.util.HashMap<String, Long> upvoteCounts = new java.util.HashMap<>();
	private final java.util.HashSet<String> upvotedByUser = new java.util.HashSet<>();
	private final java.util.HashSet<String> highlighted = new java.util.HashSet<>();
	private String userId;
	private PagedListPanel<Discussion> listPanel;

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

	/** shows the messages of the group (null -> all), from the first page */
	public void setGroup(String groupId) {
		this.groupId = groupId;
		if (this.listPanel != null)
			this.listPanel.refresh(null, true);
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
			private static final long serialVersionUID = 1L;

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

		this.listPanel = new PagedListPanel<Discussion>("list", new PagedDataSource<Discussion>() {
			private static final long serialVersionUID = 1L;

			@Override
			public List<Discussion> fetch(long offset, long limit) {
				List<Discussion> page = getDiscussionDataService().findDiscussions(buildQuery(), offset, limit);
				loadSocial(page);
				return page;
			}

			@Override
			public long size() {
				return getDiscussionDataService().countDiscussions(buildQuery());
			}

			@Override
			public IModel<Discussion> model(Discussion item) {
				return Model.of(item);
			}
		}) {
			private static final long serialVersionUID = 1L;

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

		this.listPanel.setPageSize(30);
		add(this.listPanel);
	}

	/** criteria currently selected by the user */
	private DiscussionQuery buildQuery() {
		return new DiscussionQuery().setGroupIds(groupId == null ? userGroupIds : List.of(groupId)).setSearch(search).setStatus(status).setMyContent(myContent).setSort(sort).setUserId(userId);
	}

	/** applies the current criteria from the first page and re-renders the list */
	public void refresh(AjaxRequestTarget target) {
		this.listPanel.refresh(target, true);
	}

	/** KBEE id of the session user (used for the "upvoted by me" state) */
	public void setUserId(String userId) {
		this.userId = userId;
	}

	/** one batched call for all the discussions of the page */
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
