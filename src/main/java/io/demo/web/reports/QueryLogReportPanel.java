package io.demo.web.reports;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.Logger;
import io.demo.model.Query;
import io.demo.model.User;
import io.demo.service.DTFormatter;
import io.demo.service.DateTimeService;
import io.demo.web.home.DemoHomePage;
import io.demo.web.panel.ObjectModel;
import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;

/**
 * Query log: most recent user queries within the selected range.
 */
public class QueryLogReportPanel extends AbstractReportPanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(QueryLogReportPanel.class.getName());

	private static final int MAX_QUERIES = 10000;

	private List<IModel<Query>> queries;

	private DateRange selectedRange = DateRange.LAST_7_DAYS;

	private WebMarkupContainer queriesContainer;

	public QueryLogReportPanel(String id) {
		super(id);
	}

	public DateRange getSelectedRange() {
		return selectedRange;
	}

	public void setSelectedRange(DateRange v) {
		this.selectedRange = v;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		loadRows();

		DropDownChoice<DateRange> rangeSelector = new DropDownChoice<DateRange>("queriesRangeSelector", new PropertyModel<DateRange>(this, "selectedRange"), Arrays.asList(DateRange.values()), new IChoiceRenderer<DateRange>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Object getDisplayValue(DateRange object) {
				return getString(object.getKey(), null, object.getKey());
			}

			@Override
			public String getIdValue(DateRange object, int index) {
				return object.name();
			}

			@Override
			public DateRange getObject(String id, IModel<? extends List<? extends DateRange>> choices) {
				return DateRange.valueOf(id);
			}
		});

		queriesContainer = new WebMarkupContainer("queriesContainer");
		queriesContainer.setOutputMarkupId(true);
		add(queriesContainer);

		rangeSelector.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				loadRows();
				target.add(queriesContainer);
			}
		});
		add(rangeSelector);

		ListPanel<Query> queryListPanel = new ListPanel<Query>("queryList") {
			private static final long serialVersionUID = 1L;

			@Override
			public IModel<String> getItemLabel(IModel<Query> model) {
				String userName = "";
				if (model.getObject().getLastModifiedUser() != null) {
					Optional<User> user = getUserDBService().findById(model.getObject().getLastModifiedUser().getId());
					if (user.isPresent())
						userName = user.get().getUsername();
				}
				
				DateTimeService dts = getDateTimeService();
				Optional<User> su = getSessionUser();
				String ts = dts.format(model.getObject().getLastModified(), su.map(User::getZoneId).orElse(null), su.map(User::getLocale).orElse(null), DTFormatter.day_of_week_day_of_year_standard);
				return Model.of(model.getObject().getQuery() + " <i> - " + userName + " </i> " + 
						" - <i> "  + ts +" </i>");
			}

			@Override
			public List<IModel<Query>> getItems() {
				return queries;
			}

			@Override
			protected void onClick(IModel<Query> model) {
				PageParameters parameters = new PageParameters();
				parameters.add("query", model.getObject().getQuery());
				setResponsePage(new DemoHomePage(parameters));
			}

			@Override
			protected WebMarkupContainer getListItemExpandedPanel(IModel<Query> model, ListPanelMode mode) {
				return new QueryReportExpandedPanel("expanded-panel", model);
			}
		};
		queryListPanel.setHasExpander(true);
		queryListPanel.setLiveSearch(true);
		queryListPanel.setSettings(true);
		queriesContainer.add(queryListPanel);
	}

	private void loadRows() {
		this.queries = new ArrayList<IModel<Query>>();
		try {
			ZoneId zoneId = getZoneId();
			OffsetDateTime from = selectedRange.getFrom(zoneId);
			OffsetDateTime to = selectedRange.getTo(zoneId);

			for (Query q : getQueryDBService().getRecent(MAX_QUERIES, from, to))
				queries.add(new ObjectModel<Query>(q));
		} catch (Exception e) {
			logger.error(e);
		}
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (queries != null)
			queries.forEach(m -> m.detach());
	}
}
