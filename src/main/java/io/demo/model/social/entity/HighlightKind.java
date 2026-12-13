package io.demo.model.social.entity;

/** Who highlighted a content. */
public enum HighlightKind {
	/** highlighted by an admin (posts and responses) */
	ADMIN,
	/** highlighted by the author of the post (responses only) */
	POST_AUTHOR
}
