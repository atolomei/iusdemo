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

/** Private bookmark (favorite) of a user on a content. */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "contentbookmark", uniqueConstraints = @UniqueConstraint(name = "uq_contentbookmark_content_user", columnNames = { "contentid", "userid" }), indexes = @Index(name = "ix_contentbookmark_userid", columnList = "userid"))
@Getter
@Setter
@NoArgsConstructor
public class ContentBookmark extends DemoDBObject {

	@Column(name = "contentid", nullable = false, length = 255)
	private String contentId;

	@Column(name = "userid", nullable = false, length = 255)
	private String userId;
}
