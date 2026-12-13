package io.demo.discussion.model;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Legal/content reference of a post. Not to be confused with the structural
 * relation Response -> Discussion.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DiscussionReference implements Serializable {
	private static final long serialVersionUID = 1L;

	/** optional (e.g. external norms) */
	private String targetContentId;
	private String label;
	private ReferenceType type;
	/** optional */
	private String href;

	public DiscussionReference copy() {
		return new DiscussionReference(targetContentId, label, type, href);
	}
}
