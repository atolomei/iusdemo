package io.demo.web.reports;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.service.ReportService.UsageRow;

/**
 * "Nivel de uso global": sessions, queries and contents by day.
 */
@org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation({ io.demo.model.Role.ROLE_ADMIN })
@MountPath("/reports/usage")
public class UsageGlobalReportPage extends AbstractUsageReportPage {

	private static final long serialVersionUID = 1L;

	public UsageGlobalReportPage(PageParameters parameters) {
		super(parameters);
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
