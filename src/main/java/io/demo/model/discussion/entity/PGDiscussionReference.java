package io.demo.model.discussion.entity;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import io.demo.model.DemoDBObject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Legal/content reference of a post. */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "discussionreference")
@Getter
@Setter
@NoArgsConstructor
public class PGDiscussionReference extends DemoDBObject {

	@Column(name = "postid", nullable = false)
	private Long postId;

	@Column(name = "targetcontentid", length = 255)
	private String targetContentId;

	@Column(name = "label", length = 1024)
	private String label;

	/** name of ReferenceType */
	@Column(name = "type", nullable = false, length = 32)
	private String type;

	@Column(name = "href", length = 2048)
	private String href;
}
