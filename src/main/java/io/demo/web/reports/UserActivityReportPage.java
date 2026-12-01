package io.demo.web.reports;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.service.ReportService.UsageRow;

/**
 * "Actividad por usuario": sessions, queries and contents of one user by day.
 */
@org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation({ io.demo.model.Role.ROLE_ADMIN })
@MountPath("/reports/user-activity")
public class UserActivityReportPage extends AbstractUsageReportPage {

	private static final long serialVersionUID = 1L;

	public UserActivityReportPage(PageParameters parameters) {
		super(parameters);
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
