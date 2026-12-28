package io.demo.model;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import io.demo.Logger;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import tools.jackson.databind.ObjectMapper;

/**
 * An entry of the notifications queue (table {@code notification}). Rows are
 * published by the services as part of their transactions and processed by the
 * {@code NotificationsService} worker thread.
 * 
 * <pre>
 * CREATE SEQUENCE sequence_notification_id START WITH 1 INCREMENT BY 1;
 * 
 * CREATE TABLE notification (
 *   id bigint primary key,
 *   type varchar(32) not null,
 *   status varchar(16) not null,
 *   attempts integer not null default 0,
 *   created timestamp with time zone,
 *   lastModified timestamp with time zone,
 *   nextAttemptAt timestamp with time zone,
 *   lastError varchar(2048),
 *   metadata jsonb
 * );
 * CREATE INDEX idx_notification_due ON notification (status, nextAttemptAt, id);
 * </pre>
 * 
 * <p>
 * metadata keys for type {@link #TYPE_RESPONSE}: userid, discussionPostId,
 * discussionResponseId, snippet, timestamp
 * </p>
 */
@Entity
@Table(name = "notification")
@JsonInclude(Include.NON_NULL)
@Getter
@Setter
@NoArgsConstructor
public class Notification extends JsonObject implements Identifiable {

	/** a user published a DiscussionResponse to a DiscussionPost created by another user */
	public static final String TYPE_RESPONSE = "response";

	/** a user reported a discussion or response as inappropriate: the group admins are notified */
	public static final String TYPE_REPORT = "report";

	/** an admin marked a response as not appropriate: the author of the response is notified */
	public static final String TYPE_INAPPROPRIATE = "inappropriate";

	public static final String STATUS_PENDING = "PENDING";
	public static final String STATUS_FAILED = "FAILED";

	public static final String KEY_USER_ID = "userid";
	public static final String KEY_DISCUSSION_POST_ID = "discussionPostId";
	public static final String KEY_DISCUSSION_RESPONSE_ID = "discussionResponseId";
	public static final String KEY_SNIPPET = "snippet";
	public static final String KEY_TIMESTAMP = "timestamp";
	/** reports: comma separated ids of the group admins to notify */
	public static final String KEY_ADMIN_IDS = "adminids";
	/** reports: id of the user that reported */
	public static final String KEY_REPORTER_ID = "reporterid";
	/** reports / inappropriate: the cause entered by the user */
	public static final String KEY_CAUSE = "cause";

	@JsonIgnore
	static final private ObjectMapper hb6mapper = new DemoObjectMapper();

	@JsonIgnore
	static private Logger logger = Logger.getLogger(Notification.class.getName());

	@JsonIgnore
	static final DateTimeFormatter df = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss XXX");

	@Id
	@Column(name = "id")
	@GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "sequence_notification_id")
	@SequenceGenerator(name = "sequence_notification_id", sequenceName = "sequence_notification_id", allocationSize = 1)
	private Long id;

	/** see {@link #TYPE_RESPONSE} */
	@Column(name = "ntype", nullable = false, length = 32)
	private String type;

	/** {@link #STATUS_PENDING} | {@link #STATUS_FAILED} */
	@Column(name = "status", nullable = false, length = 16)
	private String status = STATUS_PENDING;

	/** number of processing attempts already made */
	@Column(name = "attempts", nullable = false)
	private int attempts = 0;

	@Column(name = "created")
	private OffsetDateTime created;

	@Column(name = "lastModified")
	private OffsetDateTime lastModified;

	/** the notification is not processed before this instant */
	@Column(name = "nextAttemptAt")
	private OffsetDateTime nextAttemptAt;

	@Column(name = "lastError", length = 2048)
	private String lastError;

	/** info needed to process the notification */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "metadata", columnDefinition = "jsonb")
	private Map<String, String> metadata = new HashMap<>();

	public static String getIcon() {
		return Icons.Stat;
	}

	@Override
	@JsonIgnore
	public ObjectMapper getObjectMapper() {
		return hb6mapper;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + " { id: " + id + ", type: " + type + ", status: " + status + ", attempts: " + attempts
				+ (nextAttemptAt != null ? ", nextAttemptAt: " + df.format(nextAttemptAt) : "") + " }";
	}

	@Override
	public String toJSON() {
		try {
			return getObjectMapper().writeValueAsString(this);
		} catch (Exception e) {
			logger.error("Notification serialization error -> " + e.getClass().getName());
			return " { \"error\": \"" + e.getClass().getName() + "\" }";
		}
	}

	@Override
	public String getName() {
		return getClass().getSimpleName() + " " + (id != null ? id.toString() : "-");
	}

	@Override
	public String getTitle() {
		return getName();
	}
}