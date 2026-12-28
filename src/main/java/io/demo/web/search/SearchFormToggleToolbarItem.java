package io.demo.web.search;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;

import io.wktui.nav.toolbar.AjaxButtonToolbarItem;

/** Toggle button that shows / hides the general search form. */
public abstract class SearchFormToggleToolbarItem extends AjaxButtonToolbarItem<Void> {

	private static final long serialVersionUID = 1L;

	private final IModel<Boolean> active;

	public SearchFormToggleToolbarItem(String id, IModel<Boolean> active) {
		super(id);
		this.active = active;
		setIconCss("fal fa-magnifying-glass");
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		WebMarkupContainer link = (WebMarkupContainer) get("link");
		link.add(AttributeModifier.replace("class", () -> isActive() ? "btn btn-sm mt-1 ms-1 btn-neutral active" : "btn btn-sm mt-1 ms-1 btn-neutral"));
		link.add(AttributeModifier.replace("title", () -> isActive() ? "Ocultar búsqueda" : "Nueva búsqueda"));
	}

	private boolean isActive() {
		return Boolean.TRUE.equals(active.getObject());
	}

	/** re-renders the button */
	public void refresh(AjaxRequestTarget target) {
		target.add(get("link"));
	}

	@Override
	public void onDetach() {
		super.onDetach();
		active.detach();
	}
}
