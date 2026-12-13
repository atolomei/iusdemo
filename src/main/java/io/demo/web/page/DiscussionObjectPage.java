package io.demo.web.page;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.RequestHandlerExecutor.ReplaceHandlerException;
import org.apache.wicket.request.mapper.parameter.PageParameters;

import io.demo.Logger;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;
import wktui.base.INamedTab;
import wktui.base.InvisiblePanel;

/**
 * Same as {@link DemoObjectPage} but for objects that are not DB objects and
 * are identified by a String id (e.g. Ateneo / KBEE objects).
 *
 * Base page of an object with internal panels (tabs) and a toolbar. Only one
 * internal panel is visible at a time, it is switched via ajax with
 * {@link #togglePanel(String, AjaxRequestTarget)}.
 *
 * The object is received via constructor or loaded from the "id" page parameter
 * (see {@link #getObject(String)}). The initial internal panel can be set with
 * {@link #setStartTab(String)} or with the "tab" page parameter.
 *
 * Subclasses use the markup of this page (they must not have their own html).
 */
public abstract class DiscussionObjectPage<T extends Serializable> extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionObjectPage.class.getName());

	public static final String PARAM_ID = "id";
	public static final String PARAM_TAB = "tab";

	private IModel<T> model;
	private boolean modelLoaded = false;

	private String startTab;

	private List<INamedTab> tabs;
	private int currentIndex = 0;
	private WebMarkupContainer currentPanel;

	private WebMarkupContainer toolbarContainer;
	private WebMarkupContainer internalPanelContainer;

	public DiscussionObjectPage() {
		this(new PageParameters());
	}

	public DiscussionObjectPage(PageParameters parameters) {
		super(parameters);
		if (parameters != null && !parameters.get(PARAM_TAB).isEmpty())
			this.startTab = parameters.get(PARAM_TAB).toString();
	}

	public DiscussionObjectPage(IModel<T> model) {
		super(new PageParameters());
		setModel(model);
	}

	/** loads the object of the "id" page parameter */
	protected abstract Optional<T> getObject(String id);

	/**
	 * creates the (detachable) model of the object loaded from the "id" parameter
	 */
	protected abstract IModel<T> createModel(T object);

	/** internal panels (tabs) of the page */
	protected abstract List<INamedTab> getInternalPanels();

	/** toolbar items of the page, shown for every internal panel (may be null) */
	protected abstract List<ToolbarItem> getToolbarItems();

	/** toolbar items of the given internal panel (may be null) */
	protected List<ToolbarItem> getToolbarItems(INamedTab tab) {
		return null;
	}

	public IModel<T> getModel() {
		if (this.model == null && !this.modelLoaded) {
			this.modelLoaded = true;
			try {
				String id = getPageParameters().get(PARAM_ID).toOptionalString();
				if (id != null && !id.isBlank()) {
					Optional<T> o = getObject(id);
					if (o.isPresent())
						this.model = createModel(o.get());
				}
			} catch (Exception e) {
				logger.error(e);
			}
		}
		return this.model;
	}

	public void setModel(IModel<T> model) {
		this.model = model;
		this.modelLoaded = true;
	}

	public void setStartTab(String tabName) {
		this.startTab = tabName;
	}

	public String getStartTab() {
		return this.startTab;
	}

	/** true (default): the page shows an error if its object does not exist */
	protected boolean isObjectRequired() {
		return true;
	}

	/** message shown when the object of the page does not exist */
	protected IModel<String> getObjectNotFoundMessage() {
		return Model.of("Not found");
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		this.toolbarContainer = new WebMarkupContainer("toolbarContainer");
		this.toolbarContainer.setOutputMarkupPlaceholderTag(true);
		add(this.toolbarContainer);

		this.internalPanelContainer = new WebMarkupContainer("internalPanelContainer");
		this.internalPanelContainer.setOutputMarkupId(true);
		add(this.internalPanelContainer);

		if (isObjectRequired() && (getModel() == null || getModel().getObject() == null)) {
			this.toolbarContainer.add(new InvisiblePanel("toolbarItems"));
			this.internalPanelContainer.add(new ErrorPanel("internalPanel", null, getObjectNotFoundMessage()));
			return;
		}

		try {
			this.tabs = getInternalPanels();

			if (this.tabs == null || this.tabs.isEmpty()) {
				this.internalPanelContainer.add(new InvisiblePanel("internalPanel"));
			} else {
				if (this.startTab != null)
					this.currentIndex = getTabIndex(this.startTab);
				this.currentPanel = this.tabs.get(this.currentIndex).getPanel("internalPanel");
				this.internalPanelContainer.add(this.currentPanel);
			}
		} catch (ReplaceHandlerException e) {
			throw e;
		} catch (Exception e) {
			logger.error(e);
			this.internalPanelContainer.addOrReplace(new ErrorPanel("internalPanel", e));
		}

		addToolbar();
	}

	/** shows the internal panel with the given name */
	public void togglePanel(String name, AjaxRequestTarget target) {
		togglePanel(getTabIndex(name), target);
	}

	/** shows the internal panel at the given position */
	public void togglePanel(int index, AjaxRequestTarget target) {

		if (this.tabs == null || index < 0 || index >= this.tabs.size())
			return;

		if (this.currentIndex != index) {
			this.currentIndex = index;
			this.currentPanel = this.tabs.get(index).getPanel("internalPanel");
			this.internalPanelContainer.addOrReplace(this.currentPanel);
			addToolbar();
		}

		target.add(this.toolbarContainer);
		target.add(this.internalPanelContainer);
	}

	/** name of the internal panel currently shown */
	public String getCurrentTabName() {
		if (this.tabs == null || this.tabs.isEmpty())
			return null;
		return this.tabs.get(this.currentIndex).getName();
	}

	protected int getCurrentIndex() {
		return this.currentIndex;
	}

	protected WebMarkupContainer getCurrentPanel() {
		return this.currentPanel;
	}

	protected List<INamedTab> getTabs() {
		return this.tabs;
	}

	protected WebMarkupContainer getToolbarContainer() {
		return this.toolbarContainer;
	}

	protected WebMarkupContainer getInternalPanelContainer() {
		return this.internalPanelContainer;
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (this.model != null)
			this.model.detach();
	}

	private int getTabIndex(String name) {
		if (this.tabs == null || name == null)
			return 0;
		int n = 0;
		for (INamedTab tab : this.tabs) {
			if (name.equals(tab.getName()))
				return n;
			n++;
		}
		return 0;
	}

	private void addToolbar() {
		try {
			List<ToolbarItem> list = new ArrayList<ToolbarItem>();

			if (this.tabs != null && !this.tabs.isEmpty()) {
				List<ToolbarItem> local = getToolbarItems(this.tabs.get(this.currentIndex));
				if (local != null)
					list.addAll(local);
			}

			List<ToolbarItem> global = getToolbarItems();
			if (global != null)
				list.addAll(global);

			if (list.isEmpty()) {
				this.toolbarContainer.addOrReplace(new InvisiblePanel("toolbarItems"));
				return;
			}

			Toolbar toolbar = new Toolbar("toolbarItems");
			list.forEach(t -> toolbar.addItem(t));
			this.toolbarContainer.addOrReplace(toolbar);

		} catch (Exception e) {
			logger.error(e);
			this.toolbarContainer.addOrReplace(new ErrorPanel("toolbarItems", e));
		}
	}
}
