package io.demo.model.discussion.entity;

import java.time.OffsetDateTime;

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
 * A discussion or a response (single table, see {@code kind}). The title is the
 * inherited {@code name}, createdAt is {@code created} and updatedAt is
 * {@code lastModified}. The markdown is stored inline.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "discussionpost", uniqueConstraints = @UniqueConstraint(name = "uq_discussionpost_kbeeid", columnNames = { "kbeeid" }))
@Getter
@Setter
@NoArgsConstructor
public class PGDiscussionPost extends DemoDBObject {

	public static final String KIND_DISCUSSION = "DISCUSSION";
	public static final String KIND_RESPONSE = "RESPONSE";

	/** id used by the application (a KBEE id once the KBEE API is connected) */
	@Column(name = "kbeeid", nullable = false, length = 255)
	private String kbeeid;

	/** DISCUSSION | RESPONSE */
	@Column(name = "kind", nullable = false, length = 16)
	private String kind;

	@Column(name = "markdown", columnDefinition = "text")
	private String markdown;

	/** local user (users.id) */
	@Column(name = "authorid", nullable = false)
	private Long authorId;

	/** id of {@link PGDiscussionGroup} */
	@Column(name = "groupid", nullable = false)
	private Long groupId;

	/** responses only: id of the discussion post */
	@Column(name = "discussionid")
	private Long discussionId;

	/** responses only (optional): id of another response of the same discussion */
	@Column(name = "replytoid")
	private Long replyToId;

	/** discussions only: OPEN | CLOSED */
	@Column(name = "status", length = 16)
	private String status;

	/** discussions only: name of DiscussionCloseReason */
	@Column(name = "closereason", length = 32)
	private String closeReason;

	@Column(name = "closedat")
	private OffsetDateTime closedAt;

	@Column(name = "lastactivityat")
	private OffsetDateTime lastActivityAt;

	/** discussions only: kbeeid of the original discussion */
	@Column(name = "duplicateofid", length = 255)
	private String duplicateOfId;

	/** soft delete: true -> the post is not returned by any query */
	@Column(name = "deleted")
	private Boolean deleted;

	@Column(name = "deletedat")
	private OffsetDateTime deletedAt;

	/** discussions only: cause entered when marked as duplicate */
	@Column(name = "duplicatecause", columnDefinition = "text")
	private String duplicateCause;

	/** responses only: cause entered when marked as not appropriate */
	@Column(name = "inappropriatecause", columnDefinition = "text")
	private String inappropriateCause;

	public boolean isDeleted() {
		return Boolean.TRUE.equals(deleted);
	}
}
