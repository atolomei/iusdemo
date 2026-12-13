package io.demo.discussion.model;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Resource metadata. The href does not authorize downloads. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DiscussionResource implements Serializable {
	private static final long serialVersionUID = 1L;

	private String kbeeid;
	private String fileName;
	private String contentType;
	private String href;
	/** null when unknown */
	private Long size;
	private ResourceRole role;

	public DiscussionResource copy() {
		return new DiscussionResource(kbeeid, fileName, contentType, href, size, role);
	}
}
