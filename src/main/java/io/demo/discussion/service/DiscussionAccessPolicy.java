package io.demo.discussion.service;

import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionUser;

/**
 * Authorization rules of Ateneo, separated from {@link DiscussionDataService} so
 * that they can be replaced by KBEE permissions when the KBEE Server API is
 * connected. The caller (UI / functional layer) must apply them before using the
 * data service.
 */
public interface DiscussionAccessPolicy {

	/** the user may read the discussions of the group */
	boolean canRead(DiscussionUser user, DiscussionGroup group);

	/** the user may create discussions and responses in the group */
	boolean canPost(DiscussionUser user, DiscussionGroup group);

	/** the user may administer the group (members, administrators, settings) */
	boolean canAdminister(DiscussionUser user, DiscussionGroup group);
}
