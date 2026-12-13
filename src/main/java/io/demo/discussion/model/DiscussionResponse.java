package io.demo.discussion.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DiscussionResponse extends DiscussionPost {
	private static final long serialVersionUID = 1L;

	private String discussionId;
	private String discussionGroupId;
	/** optional: id of another response of the same discussion */
	private String replyToId;

	public DiscussionResponse copy() {
		DiscussionResponse r = new DiscussionResponse();
		copyTo(r);
		r.discussionId = discussionId;
		r.discussionGroupId = discussionGroupId;
		r.replyToId = replyToId;
		return r;
	}
}
