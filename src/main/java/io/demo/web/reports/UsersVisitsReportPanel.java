package io.demo.web.reports;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;

import io.demo.model.Stat;
import io.demo.model.User;
import io.demo.service.DTFormatter;
import io.demo.service.DateTimeService;
import io.wktui.struct.list.ListPanel;

/**
 * Recent user sign-ins (latest sign-in per user) within the selected range.
 */
public class UsersVisitsReportPanel extends AbstractReportPanel {

	private static final long serialVersionUID = 1L;

	private DateRange selectedRange = DateRange.LAST_7_DAYS;

	private WebMarkupContainer signinContainer;
	private List<VisitRow> rows;

	public UsersVisitsReportPanel(String id) {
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

		DropDownChoice<DateRange> rangeSelector = new DropDownChoice<DateRange>("signinRangeSelector", new PropertyModel<DateRange>(this, "selectedRange"), Arrays.asList(DateRange.values()), new IChoiceRenderer<DateRange>() {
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

		signinContainer = new WebMarkupContainer("signinContainer");
		signinContainer.setOutputMarkupId(true);
		add(signinContainer);

		rangeSelector.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				buildSigninList();
				target.add(signinContainer);
			}
		});
		add(rangeSelector);

		buildSigninList();
	}

	private void buildSigninList() {

		ZoneId zoneId = getZoneId();
		OffsetDateTime from = selectedRange.getFrom(zoneId);
		OffsetDateTime to = selectedRange.getTo(zoneId);

		List<Stat> signins = getStatDBService().getRecentSignins(from, to);

		// Keep only the most recent sign-in per user (query is already desc-ordered)
		Map<Long, Stat> latestByUser = new LinkedHashMap<>();
		for (Stat a : signins) {
			if (a.getUser() != null)
				latestByUser.putIfAbsent(a.getUser().getId(), a);
		}

		DateTimeService dts = getDateTimeService();
		Optional<User> su = getSessionUser();
		rows = new ArrayList<>();

		for (Stat a : latestByUser.values()) {
			String name = a.getUser().getDisplayname();
			String ts = dts.format(a.getTimestamp(), su.map(User::getZoneId).orElse(null), su.map(User::getLocale).orElse(null), DTFormatter.Day_of_week_day_of_year_hh_mm_ss);
			rows.add(new VisitRow(name, ts));
		}

		ListPanel<VisitRow> signinListPanel = new ListPanel<VisitRow>("signinList") {
			private static final long serialVersionUID = 1L;

			@Override
			public IModel<String> getItemLabel(IModel<VisitRow> model) {
				VisitRow row = model.getObject();
				return Model.of("<span class=\"float-start\">" + row.getName() + "</span><span class=\"float-end\">" + row.getTimestamp() + "</span>");
			}

			@Override
			public List<IModel<VisitRow>> getItems() {
				List<IModel<VisitRow>> models = new ArrayList<>();
				for (VisitRow row : rows)
					models.add(Model.of(row));
				return models;
			}
		};
		signinListPanel.setHasExpander(false);
		signinListPanel.setLiveSearch(false);
		signinListPanel.setSettings(false);
		signinContainer.addOrReplace(signinListPanel);
	}

	private static class VisitRow implements java.io.Serializable {
		private static final long serialVersionUID = 1L;
		private final String name;
		private final String timestamp;

		VisitRow(String name, String timestamp) {
			this.name = name;
			this.timestamp = timestamp;
		}

		public String getName() {
			return name;
		}

		public String getTimestamp() {
			return timestamp;
		}
	}
}
