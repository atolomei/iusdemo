package io.demo.web.component;

import java.io.Serializable;
import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

/**
 * Dropdown selector that also displays, as links below the selector, the
 * user's most recent choices (history). Clicking a link selects that option.
 * <p>
 * The history is provided by the {@code historyModel} (most recent first); the
 * component displays at most {@link #MAX_HISTORY} entries. Persisting the
 * history is up to the caller (e.g. when a search is submitted).
 * </p>
 *
 * @param <T> type of the options
 */
public class DropdownSelectorWithHistory<T extends Serializable> extends Panel {

	private static final long serialVersionUID = 1L;

	public static final int MAX_HISTORY = 5;

	private final IModel<T> selection;
	private final IModel<? extends List<? extends T>> choices;
	private final IModel<? extends List<? extends T>> history;
	private final IChoiceRenderer<T> renderer;

	private DropDownChoice<T> select;

	public DropdownSelectorWithHistory(String id, IModel<T> selection, IModel<? extends List<? extends T>> choices, IModel<? extends List<? extends T>> history, IChoiceRenderer<T> renderer) {
		super(id);
		this.selection = selection;
		this.choices = choices;
		this.history = history;
		this.renderer = renderer;
		setOutputMarkupId(true);
	}

	public DropdownSelectorWithHistory(String id, IModel<T> selection, IModel<? extends List<? extends T>> choices, IModel<? extends List<? extends T>> history, String labelProperty) {
		this(id, selection, choices, history, new ChoiceRenderer<T>(labelProperty));
	}

	@SuppressWarnings({ "unchecked", "rawtypes" })
	@Override
	protected void onInitialize() {
		super.onInitialize();

		select = new DropDownChoice<T>("select", selection, (IModel) choices, renderer);
		select.setOutputMarkupId(true);
		// never empty: "Todos" is an explicit choice
		select.setNullValid(false);
		add(select);

		add(new ListView<T>("history", (IModel) new org.apache.wicket.model.LoadableDetachableModel<List<T>>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected List<T> load() {
				List<? extends T> list = history.getObject();
				if (list == null)
					return List.of();
				return (List<T>) (list.size() > MAX_HISTORY ? list.subList(0, MAX_HISTORY) : list);
			}
		}) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<T> item) {
				final T value = item.getModelObject();
				AjaxLink<Void> link = new AjaxLink<Void>("link") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						DropdownSelectorWithHistory.this.select(value, target);
					}
				};
				link.add(new Label("label", Model.of(String.valueOf(renderer.getDisplayValue(value)))));
				item.add(link);
			}

			@Override
			public boolean isVisible() {
				return !getList().isEmpty();
			}
		});
	}

	/** Selects the option (as if chosen in the dropdown) and refreshes the panel. */
	public void select(T value, AjaxRequestTarget target) {
		selection.setObject(value);
		select.setModelObject(value);
		if (target != null)
			target.add(this);
		onSelectionChanged(value, target);
	}

	/** Called when the selection is changed by clicking a history link. */
	protected void onSelectionChanged(T value, AjaxRequestTarget target) {
	}

	public DropDownChoice<T> getSelect() {
		return select;
	}

	@Override
	protected void onDetach() {
		super.onDetach();
		selection.detach();
		choices.detach();
		history.detach();
	}
}
