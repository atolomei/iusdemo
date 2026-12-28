package io.demo.web.reports;

import java.time.ZoneId;
import java.util.Optional;

import io.demo.Logger;
import io.demo.model.User;
import io.demo.model.db.service.QueryDBService;
import io.demo.model.db.service.QueryFeedbackDBService;
import io.demo.model.db.service.StatDBService;
import io.demo.model.db.service.UserDBService;
import io.demo.service.DateTimeService;
import io.demo.service.ReportService;
import io.demo.service.ServiceLocator;
import io.demo.web.page.BasePage;
import wktui.base.BasePanel;

/**
 * Base class of the internal panels of {@link ReportsPage}.
 */
public abstract class AbstractReportPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(AbstractReportPanel.class.getName());

	public AbstractReportPanel(String id) {
		super(id);
		setOutputMarkupId(true);
	}

	protected Optional<User> getSessionUser() {
		if (getPage() instanceof BasePage)
			return ((BasePage) getPage()).getSessionUser();
		return Optional.empty();
	}

	protected ZoneId getZoneId() {
		try {
			Optional<User> u = getSessionUser();
			if (u.isPresent() && u.get().getZoneId() != null)
				return ZoneId.of(u.get().getZoneId());
		} catch (Exception e) {
			logger.error(e);
		}
		return ZoneId.systemDefault();
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}

	protected StatDBService getStatDBService() {
		return (StatDBService) ServiceLocator.getInstance().getBean(StatDBService.class);
	}

	protected io.demo.model.db.service.TokenUsageDBService getTokenUsageDBService() {
		return (io.demo.model.db.service.TokenUsageDBService) ServiceLocator.getInstance().getBean(io.demo.model.db.service.TokenUsageDBService.class);
	}

	protected DateTimeService getDateTimeService() {
		return (DateTimeService) ServiceLocator.getInstance().getBean(DateTimeService.class);
	}

	protected ReportService getReportService() {
		return (ReportService) ServiceLocator.getInstance().getBean(ReportService.class);
	}

	protected QueryDBService getQueryDBService() {
		return (QueryDBService) ServiceLocator.getInstance().getBean(QueryDBService.class);
	}

	protected QueryFeedbackDBService getQueryFeedbackDBService() {
		return (QueryFeedbackDBService) ServiceLocator.getInstance().getBean(QueryFeedbackDBService.class);
	}
}
