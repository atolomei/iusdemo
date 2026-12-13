package io.demo.model.social.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Count of one emoji on a content. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class ReactionSummary {

	private String emoji;
	private long count;
	private boolean reactedByCurrentUser;
}
