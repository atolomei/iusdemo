package io.demo.web.reports;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.Logger;
import io.demo.model.Query;
import io.demo.model.QueryFeedback;
import io.demo.model.QueryFeedbackGrade;
import io.demo.model.User;
import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;

/**
 * Most recent {@link QueryFeedback}s. For each feedback the title is "username
 * - (query id) - first letters of the query"; the expanded panel shows user,
 * date, query, grade and info.
 */
public class QueryFeedbackReportPanel extends AbstractReportPanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(QueryFeedbackReportPanel.class.getName());

	static final DateTimeFormatter df = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");

	private static final int MAX_FEEDBACKS = 1000;
	private static final int MAX_QUERY_LETTERS = 148;

	private List<FeedbackRow> rows;

	public QueryFeedbackReportPanel(String id) {
		super(id);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		loadRows();

		WebMarkupContainer feedbackContainer = new WebMarkupContainer("feedbackContainer");
		feedbackContainer.setOutputMarkupId(true);
		add(feedbackContainer);

		ListPanel<FeedbackRow> feedbackListPanel = new ListPanel<FeedbackRow>("feedbackList") {
			private static final long serialVersionUID = 1L;

			@Override
			public IModel<String> getItemLabel(IModel<FeedbackRow> model) {
				return Model.of(model.getObject().getTitle());
			}

			@Override
			public List<IModel<FeedbackRow>> getItems() {
				List<IModel<FeedbackRow>> models = new ArrayList<>();
				for (FeedbackRow row : rows)
					models.add(Model.of(row));
				return models;
			}

			@Override
			protected WebMarkupContainer getListItemExpandedPanel(IModel<FeedbackRow> model, ListPanelMode mode) {
				return new QueryFeedbackExpandedPanel("expanded-panel", model);
			}
		};
		feedbackListPanel.setHasExpander(true);
		feedbackListPanel.setLiveSearch(false);
		feedbackListPanel.setSettings(false);
		feedbackContainer.add(feedbackListPanel);
	}

	private void loadRows() {
		rows = new ArrayList<>();
		try {
			ZoneId zoneId = getZoneId();
			for (QueryFeedback f : getQueryFeedbackDBService().getRecent(MAX_FEEDBACKS)) {

				// lazy loading: load the user from the database
				User user = getUserDBService().findById(f.getLastModifiedUser().getId()).orElse(null);
				String username = (user != null) ? user.getName() : "[null]";

				// lazy loading: load the query from the database
				Query query = getQueryDBService().findById(f.getQuery().getId()).orElse(null);

				Long queryId = (query != null) ? query.getId() : null;
				String queryText = (query != null && query.getQuery() != null) ? query.getQuery() : "";

				QueryFeedbackGrade grade = f.getGradeEnum();
				String gradeName = (grade != null) ? grade.getDisplayName() : "sin calificación";

				String ts = (f.getCreated() != null) ? df.format(f.getCreated().atZoneSameInstant(zoneId)) : "";

				rows.add(new FeedbackRow(username, queryId, queryText, gradeName, f.getInfo(), ts));
			}
		} catch (Exception e) {
			logger.error(e);
		}
	}

	/** row of the report: user, query, grade, info and date */
	public static class FeedbackRow implements java.io.Serializable {
		private static final long serialVersionUID = 1L;

		private final String username;
		private final Long queryId;
		private final String query;
		private final String grade;
		private final String info;
		private final String timestamp;

		FeedbackRow(String username, Long queryId, String query, String grade, String info, String timestamp) {
			this.username = username;
			this.queryId = queryId;
			this.query = query;
			this.grade = grade;
			this.info = info;
			this.timestamp = timestamp;
		}

		/** "username - (query id) - first letters of the query" */
		public String getTitle() {
			String q = (query != null && query.length() > MAX_QUERY_LETTERS) ? query.substring(0, MAX_QUERY_LETTERS) + "…" : query;
			return username + " - (" + (queryId != null ? queryId : "-") + ") - " + q;
		}

		public String getUsername() {
			return username;
		}

		public Long getQueryId() {
			return queryId;
		}

		public String getQuery() {
			return query;
		}

		public String getGrade() {
			return grade;
		}

		public String getInfo() {
			return info;
		}

		public String getTimestamp() {
			return timestamp;
		}
	}

	/** expanded panel: user, date, query, grade and info */
	public static class QueryFeedbackExpandedPanel extends org.apache.wicket.markup.html.panel.Panel {

		private static final long serialVersionUID = 1L;

		public QueryFeedbackExpandedPanel(String id, IModel<FeedbackRow> model) {
			super(id, model);

			FeedbackRow row = model.getObject();
			add(new Label("user", row.getUsername()));
			add(new Label("date", row.getTimestamp()));
			add(new Label("query", row.getQuery()));
			add(new Label("id", row.getQueryId()));
			add(new Label("grade", row.getGrade()));
			add(new Label("info", row.getInfo() != null ? row.getInfo() : ""));
		}
	}
}
