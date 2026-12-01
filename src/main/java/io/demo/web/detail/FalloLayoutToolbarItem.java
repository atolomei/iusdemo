package io.demo.web.detail;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.wktui.nav.toolbar.AjaxButtonToolbarItem;

/**
 * Toggle button one panel / two panels layout. When the one panel layout is
 * applied the button is shown as active and the icon changes.
 */
public abstract class FalloLayoutToolbarItem extends AjaxButtonToolbarItem<Sentencia> {

	private static final long serialVersionUID = 1L;

	public static final String ICON_TWO = "fal fa-table-columns";
	public static final String ICON_ONE = "fal fa-rectangle";

	private final IModel<Boolean> onePanel;

	public FalloLayoutToolbarItem(String id, IModel<Boolean> onePanel) {
		super(id);
		this.onePanel = onePanel;
		setIconCss(ICON_TWO);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		WebMarkupContainer link = (WebMarkupContainer) get("link");

		link.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return "btn btn-sm mt-1 ms-1 " + (isOnePanel() ? "btn-neutral " : "btn-neutral");
			}
		}));

		link.add(new AttributeModifier("title", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isOnePanel() ? "Un panel (activo)" : "Dos paneles";
			}
		}));

		get("link").get("icon").add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isOnePanel() ? ICON_ONE : ICON_TWO;
			}
		}));
	}

	private boolean isOnePanel() {
		return Boolean.TRUE.equals(onePanel.getObject());
	}

	/** re-renders the button */
	public void refresh(AjaxRequestTarget target) {
		target.add(get("link"));
	}

	@Override
	public void onDetach() {
		super.onDetach();
		onePanel.detach();
	}
}
