package io.demo.web.reports;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import io.demo.service.ReportService.UsageRow;

/**
 * "Actividad por usuario": sessions, queries and contents of one user by day.
 */
public class UserActivityReportPanel extends AbstractUsageReportPanel {

	private static final long serialVersionUID = 1L;

	public UserActivityReportPanel(String id) {
		super(id);
	}

	@Override
	protected String getTabName() {
		return ReportsPage.TAB_USER_ACTIVITY;
	}

	@Override
	protected String getReportTitle() {
		return "Actividad por usuario";
	}

	@Override
	protected String getFirstColumnLabel() {
		return "Día";
	}

	@Override
	protected boolean hasUserFilter() {
		return true;
	}

	@Override
	protected List<UsageRow> loadRows(LocalDate from, LocalDate to, ZoneId zone) {
		return getReportService().activityByUser(getUserId(), from, to, zone);
	}
}
