package io.demo.discussion.service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.demo.discussion.model.DiscussionUser;
import io.demo.model.ObjectState;
import io.demo.model.User;
import io.demo.model.db.UserRepository;
import io.demo.model.db.service.UserDBService;

/** {@link UserDirectory} backed by the local application users. */
@Service
public class LocalUserDirectory implements UserDirectory {

	private final UserRepository userRepository;
	private final UserDBService userDBService;

	public LocalUserDirectory(UserRepository userRepository, UserDBService userDBService) {
		this.userRepository = userRepository;
		this.userDBService = userDBService;
	}

	static DiscussionUser toDiscussionUser(User u) {
		DiscussionUser d = new DiscussionUser(String.valueOf(u.getId()), u.getDisplayname(), u.getId(), u.getKbeeId());
		String last = u.getLastName() == null ? "" : u.getLastName().trim();
		String first = u.getFirstName() == null ? "" : u.getFirstName().trim();
		if (last.isEmpty() && first.isEmpty())
			d.setSortName(u.getName());
		else
			d.setSortName(last + (first.isEmpty() ? "" : (last.isEmpty() ? "" : ", ") + first));
		d.setFirstName(first.isEmpty() ? null : first);
		d.setLastName(last.isEmpty() ? null : last);
		return d;
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<DiscussionUser> findById(String id) {
		if (id == null || id.isBlank())
			return Optional.empty();
		try {
			return findByLocalId(Long.valueOf(id.trim()));
		} catch (NumberFormatException e) {
			return Optional.empty();
		}
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<DiscussionUser> findByLocalId(Long localId) {
		if (localId == null)
			return Optional.empty();
		return userRepository.findById(localId).filter(u -> u.getState() != ObjectState.DELETED).map(LocalUserDirectory::toDiscussionUser);
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<DiscussionUser> findByLogin(String login) {
		if (login == null || login.isBlank())
			return Optional.empty();
		return userDBService.findByUsernameOrEmailOrPhone(login.trim()).filter(u -> u.getState() != ObjectState.DELETED)
				.map(LocalUserDirectory::toDiscussionUser);
	}

	@Override
	@Transactional(readOnly = true)
	public Map<Long, DiscussionUser> findByLocalIds(Collection<Long> localIds) {
		Map<Long, DiscussionUser> map = new HashMap<>();
		if (localIds == null || localIds.isEmpty())
			return map;
		userRepository.findAllById(localIds).forEach(u -> map.put(u.getId(), toDiscussionUser(u)));
		return map;
	}

	@Override
	@Transactional(readOnly = true)
	public List<DiscussionUser> listUsers() {
		List<DiscussionUser> list = new java.util.ArrayList<>();
		userDBService.findAllSorted().forEach(u -> {
			if (u.getState() != ObjectState.DELETED)
				list.add(toDiscussionUser(u));
		});
		return list;
	}
}
