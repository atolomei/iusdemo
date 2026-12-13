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
 * Membership of a local user (users.id) in a group. Administrators are members
 * with {@code admin = true}.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "discussiongroupmember", uniqueConstraints = @UniqueConstraint(name = "uq_discussiongroupmember_group_user", columnNames = { "groupid", "userid" }))
@Getter
@Setter
@NoArgsConstructor
public class PGDiscussionGroupMember extends DemoDBObject {

	/** id of {@link PGDiscussionGroup} */
	@Column(name = "groupid", nullable = false)
	private Long groupId;

	/** id of the local user (users.id) */
	@Column(name = "userid", nullable = false)
	private Long userId;

	@Column(name = "admin", nullable = false)
	private boolean admin;
}
