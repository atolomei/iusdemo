package io.demo.discussion.service;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import io.demo.discussion.model.DiscussionUser;

/**
 * Source of the users known by Ateneo. Today it is backed by the local
 * application users ({@link LocalUserDirectory}); when application users become
 * a proxy of KBEE users (periodic sync of users and roles) only the
 * implementation changes.
 * <p>
 * The application id of a user ({@link DiscussionUser#getKbeeid()}) is the
 * string form of {@code users.id}.
 * </p>
 */
public interface UserDirectory {

	/** @param id application id of the user (users.id as string) */
	Optional<DiscussionUser> findById(String id);

	Optional<DiscussionUser> findByLocalId(Long localId);

	/** by username, email or phone */
	Optional<DiscussionUser> findByLogin(String login);

	/** users by local id; missing ids are not in the map */
	Map<Long, DiscussionUser> findByLocalIds(Collection<Long> localIds);

	/** all active users, sorted by name */
	List<DiscussionUser> listUsers();
}
