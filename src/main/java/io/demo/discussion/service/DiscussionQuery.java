package io.demo.discussion.service;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

/**
 * Criteria of a paged discussion search, see
 * {@link DiscussionDataService#findDiscussions(DiscussionQuery, long, long)}.
 */
public class DiscussionQuery implements Serializable {

	private static final long serialVersionUID = 1L;

	public enum Sort {
		LATEST_ACTIVITY, DATE_CREATED, MOST_RESPONSES, MOST_VOTES
	}

	public enum StatusFilter {
		ALL, OPEN, CLOSED
	}

	public enum MyContent {
		ALL, MY_POSTS, MY_RESPONSES, MY_STARRED
	}

	/** kbeeid of the groups to search in */
	private List<String> groupIds = new ArrayList<>();

	/** text contained in the title (case insensitive), null or blank -> any */
	private String search;

	private StatusFilter status = StatusFilter.ALL;
	private MyContent myContent = MyContent.ALL;
	private Sort sort = Sort.LATEST_ACTIVITY;

	/** application id (kbeeid) of the session user, required by {@link MyContent} filters */
	private String userId;

	public List<String> getGroupIds() {
		return groupIds;
	}

	public DiscussionQuery setGroupIds(List<String> groupIds) {
		this.groupIds = groupIds == null ? new ArrayList<>() : new ArrayList<>(groupIds);
		return this;
	}

	public String getSearch() {
		return search;
	}

	public DiscussionQuery setSearch(String search) {
		this.search = search;
		return this;
	}

	public StatusFilter getStatus() {
		return status;
	}

	public DiscussionQuery setStatus(StatusFilter status) {
		this.status = status == null ? StatusFilter.ALL : status;
		return this;
	}

	public MyContent getMyContent() {
		return myContent;
	}

	public DiscussionQuery setMyContent(MyContent myContent) {
		this.myContent = myContent == null ? MyContent.ALL : myContent;
		return this;
	}

	public Sort getSort() {
		return sort;
	}

	public DiscussionQuery setSort(Sort sort) {
		this.sort = sort == null ? Sort.LATEST_ACTIVITY : sort;
		return this;
	}

	public String getUserId() {
		return userId;
	}

	public DiscussionQuery setUserId(String userId) {
		this.userId = userId;
		return this;
	}

	public boolean hasSearch() {
		return search != null && !search.isBlank();
	}

	public DiscussionQuery copy() {
		return new DiscussionQuery().setGroupIds(groupIds).setSearch(search).setStatus(status).setMyContent(myContent).setSort(sort).setUserId(userId);
	}
}
