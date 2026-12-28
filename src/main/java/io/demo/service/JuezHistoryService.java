package io.demo.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.model.ObjectState;
import io.demo.model.User;
import io.demo.model.UserPreferences;
import io.demo.model.catalog.Juez;
import io.demo.model.db.service.UserPreferencesDBService;

/**
 * Keeps, for each user, the history of the most recent {@link Juez} selected in
 * submitted searches. Persisted in the {@code recentjudges} column of
 * {@link UserPreferences}, as a comma separated list of juez ids (most recent
 * first).
 */
@Service
public class JuezHistoryService extends BaseService {

	static private Logger logger = Logger.getLogger(JuezHistoryService.class.getName());

	public static final int MAX = 5;

	private final UserPreferencesDBService userPreferencesDBService;

	public JuezHistoryService(Settings settings, UserPreferencesDBService userPreferencesDBService) {
		super(settings);
		this.userPreferencesDBService = userPreferencesDBService;
	}

	/** ids of the user's most recent judges, most recent first (max {@link #MAX}) */
	public List<String> getRecentIds(User user) {
		List<String> ids = new ArrayList<>();
		if (user == null)
			return ids;
		try {
			Optional<UserPreferences> o = userPreferencesDBService.getByUser(user);
			if (o.isPresent() && o.get().getRecentJudges() != null)
				for (String s : o.get().getRecentJudges().split(","))
					if (!s.isBlank() && !ids.contains(s.trim()) && ids.size() < MAX)
						ids.add(s.trim());
		} catch (Exception e) {
			logger.error(e, "could not read the judges history");
		}
		return ids;
	}

	/** Records the judge as the user's most recent one ("Todos" is ignored). */
	public void record(User user, Juez juez) {
		if (user == null || juez == null || juez.isTodos())
			return;
		try {
			List<String> ids = getRecentIds(user);
			ids.remove(juez.getId());
			ids.add(0, juez.getId());
			while (ids.size() > MAX)
				ids.remove(ids.size() - 1);

			UserPreferences prefs = userPreferencesDBService.getByUser(user).orElse(null);
			if (prefs == null) {
				prefs = new UserPreferences();
				prefs.setLuser(user);
				prefs.setLastModifiedUser(user);
				prefs.setName("userpreferences-" + user.getUsername());
				prefs.setState(ObjectState.EDITION);
			}
			prefs.setRecentJudges(String.join(",", ids));
			userPreferencesDBService.save(prefs, user);

		} catch (Exception e) {
			logger.error(e, "could not save the judges history");
		}
	}
}
