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
	/** not null -> an admin marked the response as not appropriate; its text is replaced by this cause */
	private String inappropriateCause;

	public DiscussionResponse copy() {
		DiscussionResponse r = new DiscussionResponse();
		copyTo(r);
		r.discussionId = discussionId;
		r.discussionGroupId = discussionGroupId;
		r.replyToId = replyToId;
		r.inappropriateCause = inappropriateCause;
		return r;
	}
}
