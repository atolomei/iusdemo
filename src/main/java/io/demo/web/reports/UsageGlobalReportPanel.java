package io.demo.web.reports;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import io.demo.service.ReportService.UsageRow;

/**
 * "Nivel de uso global": sessions, queries and contents by day.
 */
public class UsageGlobalReportPanel extends AbstractUsageReportPanel {

	private static final long serialVersionUID = 1L;

	public UsageGlobalReportPanel(String id) {
		super(id);
	}

	@Override
	protected String getTabName() {
		return ReportsPage.TAB_USAGE;
	}

	@Override
	protected String getReportTitle() {
		return "Nivel de uso global";
	}

	@Override
	protected String getFirstColumnLabel() {
		return "Día";
	}

	@Override
	protected boolean hasCriteriaFilter() {
		return true;
	}

	@Override
	protected List<UsageRow> loadRows(LocalDate from, LocalDate to, ZoneId zone) {
		return getReportService().usageByDay(from, to, isExcludeInternal(), zone);
	}
}
