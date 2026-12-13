package io.demo.discussion.model;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class DiscussionPost implements Serializable {
	private static final long serialVersionUID = 1L;

	private String kbeeid;
	private String title;
	/** in-memory representation of the BODY resource */
	private String markdown;
	private DiscussionUser author;
	private OffsetDateTime createdAt;
	private OffsetDateTime updatedAt;
	private int upvotes;
	private List<DiscussionResource> resources = new ArrayList<>();
	private List<DiscussionReference> references = new ArrayList<>();

	/** copies the common fields (deep) into the target */
	protected void copyTo(DiscussionPost t) {
		t.kbeeid = kbeeid;
		t.title = title;
		t.markdown = markdown;
		t.author = author == null ? null : author.copy();
		t.createdAt = createdAt;
		t.updatedAt = updatedAt;
		t.upvotes = upvotes;
		resources.forEach(r -> t.resources.add(r.copy()));
		references.forEach(r -> t.references.add(r.copy()));
	}
}
