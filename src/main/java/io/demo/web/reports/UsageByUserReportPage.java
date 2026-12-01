package io.demo.web.reports;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.service.ReportService.UsageRow;

/**
 * "Nivel de uso por usuario": sessions, queries and contents by user.
 */
@org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation({ io.demo.model.Role.ROLE_ADMIN })
@MountPath("/reports/usage-users")
public class UsageByUserReportPage extends AbstractUsageReportPage {

	private static final long serialVersionUID = 1L;

	public UsageByUserReportPage(PageParameters parameters) {
		super(parameters);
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
