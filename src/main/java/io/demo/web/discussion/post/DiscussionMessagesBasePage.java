package io.demo.web.discussion.post;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.markup.html.panel.Panel;

import io.demo.Logger;
import io.demo.web.page.DemoBasePage;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.toolbar.BreadcrumbToolbarItem;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import org.apache.wicket.request.mapper.parameter.PageParameters;

/**
 * Base of the Ateneo message pages: the page header is not a jumbo header but
 * a toolbar with the breadcrumb on the left and optional items on the right.
 */
public abstract class DiscussionMessagesBasePage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionMessagesBasePage.class.getName());

	protected DiscussionMessagesBasePage(PageParameters parameters) {
		super(parameters);
	}

	/** breadcrumb of the page */
	protected abstract void fillBreadCrumb(BreadCrumb<Void> bc);

	/** items shown on the right of the header (may be empty) */
	protected List<ToolbarItem> getHeaderRightItems() {
		return new ArrayList<ToolbarItem>();
	}

	@Override
	protected Panel createHeaderPanel() {
		try {
			List<ToolbarItem> items = new ArrayList<ToolbarItem>();

			BreadCrumb<Void> bc = createBreadCrumb();
			fillBreadCrumb(bc);
			BreadcrumbToolbarItem bci = new BreadcrumbToolbarItem("item", bc);
			bci.setAlign(Align.TOP_LEFT);
			items.add(bci);

			for (ToolbarItem t : getHeaderRightItems()) {
				t.setAlign(Align.TOP_RIGHT);
				items.add(t);
			}

			return new Toolbar("page-header", items) {
				private static final long serialVersionUID = 1L;

				@Override
				public void onInitialize() {
					super.onInitialize();
					setOutputMarkupId(true);
				}
			};

		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
	}

	@Override
	protected void addListeners() {
	}
}
