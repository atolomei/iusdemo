package io.demo.web.discussion.post;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;

import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.social.service.ContentUpvoteService;
import io.demo.service.ServiceLocator;
import wktui.base.BasePanel;

/**
 * Names of the users that starred a content (at most {@link #MAX_USERS}),
 * inside a scrollable div. Loaded when rendered, so it should be created lazily.
 */
public class StarredByPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	public static final int MAX_USERS = 200;

	private final String contentId;
	private final long total;

	private final IModel<List<String>> names = new LoadableDetachableModel<List<String>>() {
		private static final long serialVersionUID = 1L;

		@Override
		protected List<String> load() {
			return loadNames();
		}
	};

	/** @param total total number of stars, used for the "and N more" note */
	public StarredByPanel(String id, String contentId, long total) {
		super(id);
		this.contentId = contentId;
		this.total = total;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new Label("empty", Model.of("-")) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return names.getObject().isEmpty();
			}
		});

		add(new ListView<String>("users", names) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<String> item) {
				item.add(new Label("name", item.getModel()));
			}
		});

		add(new Label("more", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				return "... +" + (total - names.getObject().size());
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return total > names.getObject().size() && names.getObject().size() >= MAX_USERS;
			}
		});
	}

	private List<String> loadNames() {
		ContentUpvoteService upvotes = (ContentUpvoteService) ServiceLocator.getInstance().getBean(ContentUpvoteService.class);
		List<String> ids = upvotes.findUserIdsByContent(contentId, MAX_USERS);

		Map<String, String> display = new HashMap<>();
		try {
			DiscussionDataService ds = (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
			for (DiscussionUser u : ds.getUsers())
				if (u.getKbeeid() != null && !u.getLastFirstName().isEmpty())
					display.put(u.getKbeeid(), u.getLastFirstName());
		} catch (RuntimeException e) {
			// fall back to ids
		}

		List<String> result = new ArrayList<>(ids.size());
		for (String id : ids) {
			String n = display.get(id);
			if (n == null)
				n = id.startsWith("local-") ? id.substring(6) : id;
			result.add(n);
		}
		return result;
	}

	@Override
	public void onDetach() {
		super.onDetach();
		names.detach();
	}
}
