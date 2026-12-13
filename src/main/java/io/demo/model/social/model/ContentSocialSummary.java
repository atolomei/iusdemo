package io.demo.model.social.model;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Non persistent aggregated social information of a content. */
@Getter
@Setter
@NoArgsConstructor
public class ContentSocialSummary {

	private String contentId;
	private long upvoteCount;
	private boolean upvotedByCurrentUser;
	private List<ReactionSummary> reactions = new ArrayList<>();
	private boolean bookmarkedByCurrentUser;
	private boolean subscribedByCurrentUser;
	private boolean highlightedByAdmin;
	private boolean highlightedByAuthor;
}
