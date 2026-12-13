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
 * Interest of a user in following a content. Does not generate notifications at
 * this stage.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "contentsubscription", uniqueConstraints = @UniqueConstraint(name = "uq_contentsubscription_content_user", columnNames = { "contentid", "userid" }), indexes = @Index(name = "ix_contentsubscription_userid", columnList = "userid"))
@Getter
@Setter
@NoArgsConstructor
public class ContentSubscription extends DemoDBObject {

	@Column(name = "contentid", nullable = false, length = 255)
	private String contentId;

	@Column(name = "userid", nullable = false, length = 255)
	private String userId;
}
