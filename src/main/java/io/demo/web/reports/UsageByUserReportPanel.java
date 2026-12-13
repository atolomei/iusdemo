package io.demo.web.reports;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import io.demo.service.ReportService.UsageRow;

/**
 * "Nivel de uso por usuario": sessions, queries and contents by user.
 */
public class UsageByUserReportPanel extends AbstractUsageReportPanel {

	private static final long serialVersionUID = 1L;

	public UsageByUserReportPanel(String id) {
		super(id);
	}

	@Override
	protected String getTabName() {
		return ReportsPage.TAB_USAGE_USERS;
	}

	@Override
	protected String getReportTitle() {
		return "Nivel de uso por usuario";
	}

	@Override
	protected String getFirstColumnLabel() {
		return "Usuario";
	}

	@Override
	protected List<UsageRow> loadRows(LocalDate from, LocalDate to, ZoneId zone) {
		return getReportService().usageByUser(from, to, zone);
	}
}
