package io.demo.model.discussion.entity;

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
 * PostgreSQL persistence of a discussion group (temporary, until the KBEE
 * Server API is operational). The group name is the inherited {@code name}.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "discussiongroup", uniqueConstraints = @UniqueConstraint(name = "uq_discussiongroup_kbeeid", columnNames = { "kbeeid" }))
@Getter
@Setter
@NoArgsConstructor
public class PGDiscussionGroup extends DemoDBObject {

	/** id used by the application (a KBEE id once the KBEE API is connected) */
	@Column(name = "kbeeid", nullable = false, length = 255)
	private String kbeeid;

	@Column(name = "description", columnDefinition = "text")
	private String description;

	@Column(name = "active", nullable = false)
	private boolean active = true;

	@Column(name = "membergroupid", length = 255)
	private String memberGroupId;

	@Column(name = "admingroupid", length = 255)
	private String adminGroupId;
}
