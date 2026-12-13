package io.demo.web.reports;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.link.ExternalLink;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.request.RequestHandlerExecutor.ReplaceHandlerException;
import org.apache.wicket.request.handler.resource.ResourceStreamRequestHandler;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.apache.wicket.request.resource.ContentDisposition;
import org.apache.wicket.util.resource.AbstractResourceStreamWriter;

import io.demo.Logger;
import io.demo.model.User;
import io.demo.service.ReportService;
import io.demo.service.ReportService.UsageRow;
import io.demo.web.page.DemoObjectPage;

/**
 * Base panel of the usage reports: filter form (from / to dates and optional
 * extra filters), results table (sessions, queries, contents) and CSV download
 * of the rows shown. Subclasses only provide the title, the first column and
 * the data. The markup is shared (subclasses do not have their own html).
 * 
 * The csv is downloaded with a plain url of {@link ReportsPage}
 * (/reports?tab=xxx&csv=true&from=..&to=..&user=..&exclude=..) so the download
 * does not depend on the state of the page instance.
 */
public abstract class AbstractUsageReportPanel extends AbstractReportPanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(AbstractUsageReportPanel.class.getName());

	private static final String CSV_SEPARATOR = ";";

	private String from;
	private String to;

	/** filters of the last successfully applied report */
	private String appliedFrom;
	private String appliedTo;
	private String appliedUser;
	private boolean appliedExcludeInternal;
	private Long appliedUserId;

	/** user id -> label (report with user filter) */
	private final java.util.Map<Long, String> userLabels = new java.util.HashMap<>();

	private ExternalLink csvLink;

	/** criteria: true -> exclude internal users */
	private Boolean excludeInternal = Boolean.FALSE;

	/** selected user id (report with user filter) */
	private Long userId;

	private List<UsageRow> rows = new ArrayList<>();
	private String errorMessage;

	private WebMarkupContainer resultContainer;

	public AbstractUsageReportPanel(String id) {
		super(id);
	}

	/** name of the tab of this report in {@link ReportsPage} */
	protected abstract String getTabName();

	/** Title of the report (csv name) */
	protected abstract String getReportTitle();

	/** Label of the first column of the table */
	protected abstract String getFirstColumnLabel();

	/** Loads the rows of the report, range dates are inclusive */
	protected abstract List<UsageRow> loadRows(LocalDate from, LocalDate to, ZoneId zone) throws Exception;

	/** the report has the "user" selector */
	protected boolean hasUserFilter() {
		return false;
	}

	/** the report has the "inclusion criteria" selector */
	protected boolean hasCriteriaFilter() {
		return false;
	}

	protected boolean isExcludeInternal() {
		return Boolean.TRUE.equals(excludeInternal);
	}

	protected Long getUserId() {
		return userId;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		LocalDate today = LocalDate.now(getZoneId());
		this.from = today.minusDays(6).toString();
		this.to = today.toString();

		Form<Void> form = new Form<Void>("form");
		add(form);

		// user selector
		WebMarkupContainer userContainer = new WebMarkupContainer("userContainer");
		userContainer.setVisible(hasUserFilter());
		form.add(userContainer);

		final List<Long> userIds = new ArrayList<>();
		if (hasUserFilter()) {
			for (User u : getUserDBService().findAllSorted()) {
				userIds.add(u.getId());
				userLabels.put(u.getId(), ReportService.lastFirstName(u));
			}
			if (!userIds.isEmpty())
				userId = userIds.get(0);
		}

		DropDownChoice<Long> userChoice = new DropDownChoice<Long>("user", new PropertyModel<Long>(this, "userId"), userIds, new IChoiceRenderer<Long>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Object getDisplayValue(Long object) {
				return userLabels.get(object);
			}

			@Override
			public String getIdValue(Long object, int index) {
				return object.toString();
			}

			@Override
			public Long getObject(String id, IModel<? extends List<? extends Long>> choices) {
				return Long.valueOf(id);
			}
		});
		userChoice.setNullValid(false);
		userContainer.add(userChoice);

		// dates
		form.add(new TextField<String>("from", new PropertyModel<String>(this, "from")).add(new AttributeModifier("type", "date")));
		form.add(new TextField<String>("to", new PropertyModel<String>(this, "to")).add(new AttributeModifier("type", "date")));

		// inclusion criteria
		WebMarkupContainer criteriaContainer = new WebMarkupContainer("criteriaContainer");
		criteriaContainer.setVisible(hasCriteriaFilter());
		form.add(criteriaContainer);

		DropDownChoice<Boolean> criteria = new DropDownChoice<Boolean>("criteria", new PropertyModel<Boolean>(this, "excludeInternal"), Arrays.asList(Boolean.FALSE, Boolean.TRUE), new IChoiceRenderer<Boolean>() {
			private static final long serialVersionUID = 1L;

			@Override
			public Object getDisplayValue(Boolean object) {
				return Boolean.TRUE.equals(object) ? "Excluir usuarios internos" : "Todos";
			}

			@Override
			public String getIdValue(Boolean object, int index) {
				return object.toString();
			}

			@Override
			public Boolean getObject(String id, IModel<? extends List<? extends Boolean>> choices) {
				return Boolean.valueOf(id);
			}
		});
		criteria.setNullValid(false);
		criteriaContainer.add(criteria);

		resultContainer = new WebMarkupContainer("resultContainer");
		resultContainer.setOutputMarkupId(true);
		add(resultContainer);

		form.add(new AjaxButton("apply", form) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				buildReport();
				target.add(resultContainer);
				target.add(csvLink);
			}
		});

		csvLink = new ExternalLink("csv", new IModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return getCsvUrl();
			}
		});
		csvLink.setOutputMarkupId(true);
		form.add(csvLink);

		// csv request: /reports?tab=xxx&csv=true&from=..&to=..&user=..&exclude=..
		PageParameters pp = getPage().getPageParameters();
		if (pp != null && pp.get("csv").toBoolean(false) && getTabName().equals(pp.get(DemoObjectPage.PARAM_TAB).toString())) {

			if (pp.get("from").toString() != null)
				this.from = pp.get("from").toString();
			if (pp.get("to").toString() != null)
				this.to = pp.get("to").toString();
			if (hasUserFilter() && !pp.get("user").isNull())
				this.userId = pp.get("user").toOptionalLong();
			this.excludeInternal = pp.get("exclude").toBoolean(false);

			buildReport();

			if (errorMessage == null)
				throw new ReplaceHandlerException(createDownloadHandler(), true);
		}

		buildReport();
	}

	/** url of the csv for the filters last applied */
	private String getCsvUrl() {

		if (errorMessage != null || appliedFrom == null)
			return "#";

		PageParameters pp = new PageParameters();
		pp.set(DemoObjectPage.PARAM_TAB, getTabName());
		pp.set("csv", "true");
		pp.set("from", appliedFrom);
		pp.set("to", appliedTo);
		if (hasUserFilter() && appliedUserId != null)
			pp.set("user", appliedUserId);
		if (hasCriteriaFilter())
			pp.set("exclude", appliedExcludeInternal);

		return urlFor(ReportsPage.class, pp).toString();
	}

	private void buildReport() {

		this.errorMessage = null;
		this.rows = new ArrayList<>();

		try {
			LocalDate f = (from != null && !from.isBlank()) ? LocalDate.parse(from) : null;
			LocalDate t = (to != null && !to.isBlank()) ? LocalDate.parse(to) : null;

			if (f == null || t == null)
				errorMessage = "Debe indicar las fechas Desde y Hasta";
			else if (t.isBefore(f))
				errorMessage = "La fecha Hasta debe ser posterior o igual a la fecha Desde";
			else if (hasUserFilter() && userId == null)
				errorMessage = "Debe seleccionar un usuario";
			else {
				this.rows = new ArrayList<>(loadRows(f, t, getZoneId()));
				// snapshot of the filters the rows on screen (and the csv) correspond to
				this.appliedFrom = f.toString();
				this.appliedTo = t.toString();
				this.appliedUser = hasUserFilter() ? userLabels.get(userId) : null;
				this.appliedExcludeInternal = hasCriteriaFilter() && isExcludeInternal();
				this.appliedUserId = hasUserFilter() ? userId : null;
			}

		} catch (Exception e) {
			logger.error(e);
			errorMessage = "Error generando el reporte: " + e.getClass().getSimpleName();
		}

		renderResults();
	}

	private void renderResults() {

		resultContainer.removeAll();

		Label error = new Label("error", new PropertyModel<String>(this, "errorMessage"));
		error.setVisible(errorMessage != null);
		resultContainer.add(error);

		resultContainer.add(new Label("firstColumn", getFirstColumnLabel()));

		resultContainer.add(new ListView<UsageRow>("rows", rows) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<UsageRow> item) {
				UsageRow row = item.getModelObject();
				item.add(new Label("label", row.getLabel()));
				item.add(number("sessions", row.getSessions()));
				item.add(number("queries", row.getQueries()));
				item.add(number("contents", row.getContents()));
				item.add(number("relevant", row.getRelevant()));
			}
		});

		long ts = 0, tq = 0, tc = 0, tr = 0;
		for (UsageRow r : rows) {
			ts += r.getSessions();
			tq += r.getQueries();
			tc += r.getContents();
			tr += r.getRelevant();
		}
		resultContainer.add(number("totalSessions", ts));
		resultContainer.add(number("totalQueries", tq));
		resultContainer.add(number("totalContents", tc));
		resultContainer.add(number("totalRelevant", tr));
	}

	/** Label with the css used for the non zero / zero values */
	private Label number(String id, long value) {
		Label l = new Label(id, Long.toString(value));
		l.add(new AttributeModifier("class", value > 0 ? "alert alert-info" : "alert alert-neutral"));
		return l;
	}

	// ---------------------------------------------------------------- csv

	private ResourceStreamRequestHandler createDownloadHandler() {

		final byte[] data = buildCsv().getBytes(StandardCharsets.UTF_8);

		AbstractResourceStreamWriter stream = new AbstractResourceStreamWriter() {
			private static final long serialVersionUID = 1L;

			@Override
			public void write(OutputStream output) throws IOException {
				output.write(0xEF); // utf-8 BOM so Excel detects the encoding
				output.write(0xBB);
				output.write(0xBF);
				output.write(data);
			}

			@Override
			public String getContentType() {
				return "text/csv; charset=UTF-8";
			}
		};

		StringBuilder fn = new StringBuilder(slug(getReportTitle()));
		if (appliedUser != null)
			fn.append("-").append(slug(appliedUser));
		fn.append("-desde-").append(appliedFrom).append("-hasta-").append(appliedTo);
		if (hasCriteriaFilter())
			fn.append(appliedExcludeInternal ? "-sin-usuarios-internos" : "-todos");
		String name = fn.append(".csv").toString();

		ResourceStreamRequestHandler handler = new ResourceStreamRequestHandler(stream, name);
		handler.setContentDisposition(ContentDisposition.ATTACHMENT);
		return handler;
	}

	private static String slug(String s) {
		String n = java.text.Normalizer.normalize(s == null ? "" : s, java.text.Normalizer.Form.NFD).replaceAll("\\p{M}", "");
		return n.toLowerCase().replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
	}

	private String buildCsv() {
		StringBuilder sb = new StringBuilder();
		sb.append(csv(getFirstColumnLabel())).append(CSV_SEPARATOR).append("Sesiones").append(CSV_SEPARATOR).append("Consultas").append(CSV_SEPARATOR).append("Contenidos").append(CSV_SEPARATOR).append("Relevante").append("\r\n");
		for (UsageRow r : rows) {
			sb.append(csv(r.getLabel())).append(CSV_SEPARATOR).append(r.getSessions()).append(CSV_SEPARATOR).append(r.getQueries()).append(CSV_SEPARATOR).append(r.getContents()).append(CSV_SEPARATOR).append(r.getRelevant()).append("\r\n");
		}
		return sb.toString();
	}

	private static String csv(String s) {
		if (s == null)
			return "";
		return "\"" + s.replace("\"", "\"\"") + "\"";
	}

	public String getErrorMessage() {
		return errorMessage;
	}
}
