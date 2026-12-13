package io.demo.web.panel;

import java.util.Optional;

import org.apache.wicket.model.IModel;

import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.User;
import io.demo.model.db.service.QueryDBService;
import io.demo.model.db.service.QueryFeedbackDBService;
import io.demo.model.db.service.StatDBService;
import io.demo.model.db.service.UserDBService;
import io.demo.model.dev.FalloDevService;
import io.demo.model.social.service.ContentHighlightService;
import io.demo.model.social.service.ContentUpvoteService;
import io.demo.service.DateTimeService;
import io.demo.service.ReportService;
import io.demo.service.ServiceLocator;
import io.demo.web.page.BasePage;
import wktui.base.ModelPanel;

public class DemoModelPanel<T> extends ModelPanel<T> {

	private static final long serialVersionUID = 1L;

	public DemoModelPanel(String id, IModel<T> model) {
		super(id, model);
		// TODO Auto-generated constructor stub
	}

	public FalloDevService getFalloDevService() {
		return (FalloDevService) ServiceLocator.getInstance().getBean(FalloDevService.class);
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}

	protected StatDBService getStatDBService() {
		return (StatDBService) ServiceLocator.getInstance().getBean(StatDBService.class);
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

	protected DiscussionDataService getDiscussionDataService() {
		return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	}
	
	
	protected ContentHighlightService getContentHighlightService() {
		return (ContentHighlightService) ServiceLocator.getInstance().getBean(ContentHighlightService.class);
	
	}
	
	protected ContentUpvoteService getContentUpvoteService() {
		return (ContentUpvoteService) ServiceLocator.getInstance().getBean(ContentUpvoteService.class);
	
	}
	
	
	protected Optional<User> getSessionUser() {
		if (getPage() instanceof BasePage)
			return ((BasePage) getPage()).getSessionUser();
		return Optional.empty();
	}

}
