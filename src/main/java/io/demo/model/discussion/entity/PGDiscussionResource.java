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

/** Resource metadata of a post (the markdown body itself is stored inline in the post). */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "discussionresource")
@Getter
@Setter
@NoArgsConstructor
public class PGDiscussionResource extends DemoDBObject {

	@Column(name = "postid", nullable = false)
	private Long postId;

	@Column(name = "kbeeid", nullable = false, length = 255)
	private String kbeeid;

	@Column(name = "filename", length = 1024)
	private String fileName;

	@Column(name = "contenttype", length = 255)
	private String contentType;

	@Column(name = "href", length = 2048)
	private String href;

	@Column(name = "size")
	private Long size;

	/** name of ResourceRole */
	@Column(name = "role", nullable = false, length = 16)
	private String role;
}
