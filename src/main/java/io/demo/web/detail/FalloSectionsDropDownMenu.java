package io.demo.web.detail;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.markup.html.pages.RedirectPage;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.judicial.Sentencia;
import io.demo.service.ServiceLocator;
import io.demo.service.Settings;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.LinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;

/**
 * Dropdown with the sections of a Fallo. Selecting an item fires a
 * {@link SectionAjaxEvent}.
 */
public class FalloSectionsDropDownMenu extends io.wktui.nav.toolbar.DropDownMenuToolbarItem<Sentencia> {

	private static final long serialVersionUID = 1L;

	public FalloSectionsDropDownMenu(String id, IModel<Sentencia> model, Align align) {
		super(id, model, Model.of("Secciones"), align);
		setMenuAlignEnd(true);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		io.demo.model.User user = io.demo.web.WebSessionUser.get().orElse(null);
		io.demo.model.db.service.ServerConfigurationDBService cfg = (io.demo.model.db.service.ServerConfigurationDBService) io.demo.service.ServiceLocator.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class);

		for (final FalloSectionType section : FalloSectionType.values()) {

			if (!cfg.isSectionEnabled(section, user))
				continue;

			addItem(new MenuItemFactory<Sentencia>() {
				private static final long serialVersionUID = 1L;

				@Override
				public MenuItemPanel<Sentencia> getItem(String id) {
					return new AjaxLinkMenuItem<Sentencia>(id, getModel()) {
						private static final long serialVersionUID = 1L;

						@Override
						public void onClick(AjaxRequestTarget target) {
							fire(new SectionAjaxEvent(section, target));
						}

						@Override
						public IModel<String> getLabel() {
							return Model.of(section.getLabel());
						}
					};
				}
			});

		}

		addItem(new io.wktui.nav.menu.MenuItemFactory<Sentencia>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Sentencia> getItem(String id) {
				return new io.wktui.nav.menu.SeparatorMenuItem<Sentencia>(id) {
					private static final long serialVersionUID = 1L;
				};
			}
		});

		addItem(new io.wktui.nav.menu.MenuItemFactory<Sentencia>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Sentencia> getItem(String id) {
				return new LinkMenuItem<Sentencia>(id) {
					private static final long serialVersionUID = 1L;

					@Override
					public IModel<String> getLabel() {
						return Model.of("Abrir en Portal	 Corte Suprema");
					}

					@Override
					public void onClick() {
						setResponsePage(new RedirectPage( getFalloExternalUrl()));

					}
					public String getTarget() {
						return "_blank";
					}
				
				};
			}
		});

	}
	
	public String getFalloExternalUrl() {
		String base = getSettingsService().getBasePJSFUrl();
		return base + getModel().getObject().getPjsfid();
	}

	protected Settings getSettingsService() {
		return (Settings) ServiceLocator.getInstance().getBean(Settings.class);
	}
}
