package io.demo.web.reports;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;

import io.demo.model.TokenUsage;

/**
 * "Tokens por día": spend (USD) and tokens per day, one column per provider
 * (all its api keys added) and the total. Days are UTC days, as collected.
 */
public class TokenUsageReportPanel extends AbstractReportPanel {

	private static final long serialVersionUID = 1L;

	private DateRange selectedRange = DateRange.LAST_30_DAYS;

	private WebMarkupContainer tableContainer;
	private List<String> providers = new ArrayList<>();
	private List<Row> rows = new ArrayList<>();

	public TokenUsageReportPanel(String id) {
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

		DropDownChoice<DateRange> rangeSelector = new DropDownChoice<DateRange>("rangeSelector", new PropertyModel<DateRange>(this, "selectedRange"), Arrays.asList(DateRange.values()), new IChoiceRenderer<DateRange>() {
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

		tableContainer = new WebMarkupContainer("tableContainer");
		tableContainer.setOutputMarkupId(true);
		add(tableContainer);

		rangeSelector.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				load();
				target.add(tableContainer);
			}
		});
		add(rangeSelector);

		tableContainer.add(new ListView<String>("providerHeaders", new org.apache.wicket.model.LoadableDetachableModel<List<String>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<String> load() {
				return providers;
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<String> item) {
				item.add(new Label("providerName", item.getModelObject()));
			}
		});

		tableContainer.add(new ListView<Row>("rows", new org.apache.wicket.model.LoadableDetachableModel<List<Row>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<Row> load() {
				return rows;
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Row> item) {
				Row r = item.getModelObject();
				item.add(new Label("day", r.day));
				item.add(new ListView<String>("cells", r.cells) {
					private static final long serialVersionUID = 1L;

					@Override
					protected void populateItem(ListItem<String> cell) {
						cell.add(new Label("cell", cell.getModelObject()));
					}
				});
				item.add(new Label("total", r.total));
				if (r.isTotalRow)
					item.add(org.apache.wicket.AttributeModifier.append("class", "fw-bold"));
			}
		});

		load();
	}

	private void load() {

		ZoneId zoneId = getZoneId();
		OffsetDateTime from = selectedRange.getFrom(zoneId);
		OffsetDateTime to = selectedRange.getTo(zoneId);

		List<TokenUsage> list = getTokenUsageDBService().findBetween(from, to);

		TreeSet<String> provs = new TreeSet<>();
		/** day -> provider -> [tokens, spent] */
		Map<LocalDate, Map<String, double[]>> byDay = new TreeMap<>(java.util.Comparator.reverseOrder());

		for (TokenUsage u : list) {
			provs.add(u.getProviderId());
			LocalDate d = u.getFrom().withOffsetSameInstant(ZoneOffset.UTC).toLocalDate();
			double[] acc = byDay.computeIfAbsent(d, k -> new TreeMap<>()).computeIfAbsent(u.getProviderId(), k -> new double[2]);
			acc[0] += u.getTotalTokens() != null ? u.getTotalTokens() : 0;
			acc[1] += u.getTotalSpent() != null ? u.getTotalSpent() : 0;
		}

		providers = new ArrayList<>(provs);
		rows = new ArrayList<>();

		double[] grand = new double[2];
		double[][] colTotals = new double[providers.size()][2];

		for (Map.Entry<LocalDate, Map<String, double[]>> e : byDay.entrySet()) {
			List<String> cells = new ArrayList<>();
			double dayTokens = 0, daySpent = 0;
			for (int i = 0; i < providers.size(); i++) {
				double[] a = e.getValue().get(providers.get(i));
				if (a == null) {
					cells.add("-");
					continue;
				}
				cells.add(format(a));
				colTotals[i][0] += a[0];
				colTotals[i][1] += a[1];
				dayTokens += a[0];
				daySpent += a[1];
			}
			grand[0] += dayTokens;
			grand[1] += daySpent;
			rows.add(new Row(e.getKey().toString(), cells, format(new double[] { dayTokens, daySpent }), false));
		}

		if (!rows.isEmpty()) {
			List<String> cells = new ArrayList<>();
			for (double[] c : colTotals)
				cells.add(format(c));
			rows.add(new Row("Total", cells, format(grand), true));
		}
	}

	private static String format(double[] a) {
		//return String.format(Locale.US, "%,.2f (%,d tk)", a[1], (long) a[0]);

		return String.format(Locale.US, "%,8.2f", a[1]);

		
	}

	private static class Row implements java.io.Serializable {
		private static final long serialVersionUID = 1L;
		final String day;
		final List<String> cells;
		final String total;
		final boolean isTotalRow;

		Row(String day, List<String> cells, String total, boolean isTotalRow) {
			this.day = day;
			this.cells = cells;
			this.total = total;
			this.isTotalRow = isTotalRow;
		}
	}
}
