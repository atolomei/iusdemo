package io.demo.discussion.service;

import org.springframework.stereotype.Service;

import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionUser;

/**
 * Local policy: members of an active group can read and post, administrators
 * of the group can administer it. Users are compared by application id.
 */
@Service
public class LocalDiscussionAccessPolicy implements DiscussionAccessPolicy {

	@Override
	public boolean canRead(DiscussionUser user, DiscussionGroup group) {
		return group != null && group.isActive() && contains(group.getMembers(), user);
	}

	@Override
	public boolean canPost(DiscussionUser user, DiscussionGroup group) {
		return canRead(user, group);
	}

	@Override
	public boolean canAdminister(DiscussionUser user, DiscussionGroup group) {
		return group != null && contains(group.getAdministrators(), user);
	}

	private static boolean contains(java.util.List<DiscussionUser> list, DiscussionUser user) {
		return user != null && user.getKbeeid() != null && list.stream().anyMatch(u -> user.getKbeeid().equals(u.getKbeeid()));
	}
}
