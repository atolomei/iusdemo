package io.demo.web.search;

import java.io.Serializable;
import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.form.IChoiceRenderer;
import org.apache.wicket.model.IModel;

import io.wktui.nav.menu.MenuItemPanel;

/**
 * Menu item with a label and an inline selector. Calls
 * {@link #onSelect(Serializable, AjaxRequestTarget)} when the selection
 * changes.
 */
public abstract class InlineSelectorMenuItem<V extends Serializable> extends MenuItemPanel<Void> {

	private static final long serialVersionUID = 1L;

	private final IModel<String> label;
	private final IModel<V> selected;
	private final List<V> choices;
	private final IChoiceRenderer<V> renderer;

	public InlineSelectorMenuItem(String id, IModel<String> label, IModel<V> selected, List<V> choices, IChoiceRenderer<V> renderer) {
		super(id);
		this.label = label;
		this.selected = selected;
		this.choices = choices;
		this.renderer = renderer;
	}

	public IModel<String> getLabel() {
		return label;
	}

	protected abstract void onSelect(V value, AjaxRequestTarget target);

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new Label("label", label));

		DropDownChoice<V> select = new DropDownChoice<V>("select", selected, choices, renderer);
		select.setNullValid(false);
		select.add(new AjaxFormComponentUpdatingBehavior("change") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				onSelect(selected.getObject(), target);
			}
		});
		add(select);
	}

	@Override
	public void onDetach() {
		super.onDetach();
		selected.detach();
		label.detach();
	}
}
