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
 * Highlight of a content (post or response, canonical KBEE id). At most one per
 * content and {@link HighlightKind}; removing the highlight deletes the row.
 * {@code userId} is the external KBEE id of the user that highlighted.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "contenthighlight", uniqueConstraints = @UniqueConstraint(name = "uq_contenthighlight_content_kind", columnNames = { "contentid", "kind" }))
@Getter
@Setter
@NoArgsConstructor
public class ContentHighlight extends DemoDBObject {

	@Column(name = "contentid", nullable = false, length = 255)
	private String contentId;

	/** name of a {@link HighlightKind} */
	@Column(name = "kind", nullable = false, length = 32)
	private String kind;

	@Column(name = "userid", nullable = false, length = 255)
	private String userId;
}
