package io.demo.discussion.model;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class Discussion extends DiscussionPost {
	private static final long serialVersionUID = 1L;

	private DiscussionGroup group;
	private DiscussionStatus status;
	private DiscussionCloseReason closeReason;
	private OffsetDateTime closedAt;
	private OffsetDateTime lastActivityAt;
	private String duplicateOfId;
	/** cause entered when the discussion was marked as duplicate */
	private String duplicateCause;
	private List<DiscussionResponse> responses = new ArrayList<>();
	/** total number of responses (also available when the responses are not copied) */
	private int responseCount;

	/**
	 * Deep copy.
	 *
	 * @param detail if false the markdown and the responses are not copied
	 *               (metadata only)
	 */
	public Discussion copy(boolean detail) {
		Discussion d = new Discussion();
		copyTo(d);
		d.group = group == null ? null : group.copy();
		d.status = status;
		d.closeReason = closeReason;
		d.closedAt = closedAt;
		d.lastActivityAt = lastActivityAt;
		d.duplicateOfId = duplicateOfId;
		d.duplicateCause = duplicateCause;
		d.responseCount = responses.size();
		if (detail)
			responses.forEach(r -> d.responses.add(r.copy()));
		else
			d.setMarkdown(null);
		return d;
	}
}
