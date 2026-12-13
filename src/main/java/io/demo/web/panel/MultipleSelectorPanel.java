package io.demo.web.panel;

import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;

import io.wktui.struct.list.ListPanel;
import io.wktui.struct.list.ListPanelMode;
import wktui.base.BasePanel;
import wktui.base.LabelAjaxLinkPanel;

/**
 * Port of dellemuse MultipleSelectorPanel. Shows a list of candidate objects,
 * each one with a "+" button that calls
 * {@link #onObjectSelect(IModel, AjaxRequestTarget)}.
 *
 * The list is read via {@link #getList()} on every render, so callers can
 * mutate it (or override getList) and refresh the panel via ajax.
 */
public abstract class MultipleSelectorPanel<T> extends BasePanel {

	private static final long serialVersionUID = 1L;

	private List<IModel<T>> list;
	private IModel<String> title;

	private WebMarkupContainer titleContainer;
	private WebMarkupContainer itemsContainer;
	private ListPanel<T> listPanel;

	/** title of the candidate (html allowed) */
	protected abstract IModel<String> getObjectTitle(IModel<T> model);

	protected abstract void onObjectSelect(IModel<T> model, AjaxRequestTarget target);

	public MultipleSelectorPanel(String id, List<IModel<T>> list) {
		this(id, list, null);
	}

	public MultipleSelectorPanel(String id, List<IModel<T>> list, IModel<String> title) {
		super(id);
		this.list = list;
		this.title = title;
		setOutputMarkupId(true);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		this.titleContainer = new WebMarkupContainer("titleContainer");
		this.titleContainer.setOutputMarkupId(true);
		this.titleContainer.setVisible(getTitle() != null);
		this.titleContainer.add(new Label("title", getTitle()));
		add(this.titleContainer);

		this.itemsContainer = new WebMarkupContainer("itemsContainer");
		this.itemsContainer.setOutputMarkupId(true);
		add(this.itemsContainer);

		renderPanel();
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (this.list != null)
			this.list.forEach(i -> i.detach());
	}

	public List<IModel<T>> getList() {
		return this.list;
	}

	public void setList(List<IModel<T>> list) {
		this.list = list;
	}

	protected IModel<String> getTitle() {
		return this.title;
	}

	protected boolean isLiveSearch() {
		return true;
	}

	protected void onClick(IModel<T> model) {
	}

	protected boolean isClickable() {
		return false;
	}

	protected WebMarkupContainer getObjectMenu(String id, IModel<T> model) {

		LabelAjaxLinkPanel<T> b = new LabelAjaxLinkPanel<T>(id, null, model, "fa-solid fa-plus") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				MultipleSelectorPanel.this.onObjectSelect(getModel(), target);
			}
		};
		b.setLinkCss("btn btn-sm btn-outline-primary");
		return b;
	}

	private void renderPanel() {

		this.listPanel = new ListPanel<T>("items") {

			private static final long serialVersionUID = 1L;

			@Override
			public List<IModel<T>> getItems() {
				return MultipleSelectorPanel.this.getList();
			}

			@Override
			public IModel<String> getItemLabel(IModel<T> model) {
				return MultipleSelectorPanel.this.getObjectTitle(model);
			}

			@Override
			protected Panel getListItemPanel(IModel<T> model, ListPanelMode mode) {

				return new DiscussionListItemPanel<T>("row-element", model) {
					private static final long serialVersionUID = 1L;

					@Override
					public IModel<String> getTitle() {
						return MultipleSelectorPanel.this.getObjectTitle(getModel());
					}

					@Override
					protected void onClick() {
						MultipleSelectorPanel.this.onClick(getModel());
					}

					@Override
					protected boolean isClickable() {
						return MultipleSelectorPanel.this.isClickable();
					}

					@Override
					protected WebMarkupContainer getMenu(String id) {
						return MultipleSelectorPanel.this.getObjectMenu(id, getModel());
					}

					@Override
					public String getIconCss() {
						 
						return null;
					}
				};
			}
		};

		this.listPanel.setHasExpander(false);
		this.listPanel.setSettings(false);
		this.listPanel.setLiveSearch(isLiveSearch());
		this.itemsContainer.addOrReplace(this.listPanel);
	}
}
