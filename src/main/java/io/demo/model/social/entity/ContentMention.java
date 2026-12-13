package io.demo.model.social.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import io.demo.model.DemoDBObject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Derived index of the users mentioned in the Markdown of a content. The
 * Markdown in KBEE is the source of truth; this table stores no positions.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "contentmention", uniqueConstraints = @UniqueConstraint(name = "uq_contentmention_content_user", columnNames = { "contentid", "mentioneduserid" }), indexes = @Index(name = "ix_contentmention_mentioneduserid", columnList = "mentioneduserid"))
@Getter
@Setter
@NoArgsConstructor
public class ContentMention extends DemoDBObject {

	@Column(name = "contentid", nullable = false, length = 255)
	private String contentId;

	@Column(name = "mentioneduserid", nullable = false, length = 255)
	private String mentionedUserId;
}
