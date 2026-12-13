package io.demo.model.social.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import io.demo.model.DemoDBObject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Upvote of a user (external KBEE id) on a content (canonical KBEE id). One
 * upvote per user and content; removing the upvote deletes the row.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "contentupvote", uniqueConstraints = @UniqueConstraint(name = "uq_contentupvote_content_user", columnNames = { "contentid", "userid" }))
@Getter
@Setter
@NoArgsConstructor
public class ContentUpvote extends DemoDBObject {

	@Column(name = "contentid", nullable = false, length = 255)
	private String contentId;

	@Column(name = "userid", nullable = false, length = 255)
	private String userId;
}
