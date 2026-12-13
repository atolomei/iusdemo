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
 * Emoji reaction of a user on a content. A user may have several different
 * reactions on the same content. The emoji is a Unicode string in its canonical
 * form (see {@code EmojiCatalog}).
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "contentreaction", uniqueConstraints = @UniqueConstraint(name = "uq_contentreaction_content_user_emoji", columnNames = { "contentid", "userid", "emoji" }), indexes = @Index(name = "ix_contentreaction_content_emoji", columnList = "contentid, emoji"))
@Getter
@Setter
@NoArgsConstructor
public class ContentReaction extends DemoDBObject {

	@Column(name = "contentid", nullable = false, length = 255)
	private String contentId;

	@Column(name = "userid", nullable = false, length = 255)
	private String userId;

	@Column(name = "emoji", nullable = false, length = 32)
	private String emoji;
}
