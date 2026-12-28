package io.demo.web.panel;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.image.Image;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.request.resource.PackageResourceReference;

import org.apache.wicket.model.Model;

import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.wktui.nav.menu.MainMenu;
import wktui.base.ModelPanel;

public class GlobalTopPanel extends ModelPanel<User> {

	private static final long serialVersionUID = 1L;
	private Panel userGlobalTopPanel;

	public GlobalTopPanel(String id, IModel<User> model) {
		super(id, model);
	}

	@Override
	public void onDetach() {
		super.onDetach();
	}

	protected io.demo.model.ServerConfiguration getServerConfiguration() {
		return ((io.demo.model.db.service.ServerConfigurationDBService) ServiceLocator.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class)).getCachedConfiguration();
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		if (getModel() != null) {
			// this.userGlobalTopPanel = new UserGlobalTopPanel("userGlobalTopPanel",
			// getModel());
			// HelpDropDownMenu help = new HelpDropDownMenu("help", getModel());
			// add(help);

		} else {
			// this.userGlobalTopPanel = new InvisiblePanel("userGlobalTopPanel");
			// add(new InvisiblePanel("help"));

		}

		// add(this.userGlobalTopPanel);

		String organization = getServerConfiguration().getOrganization();
		add(new Label("organization", Model.of(organization != null && !organization.isBlank() ? organization : "PJSF")));

		String name = getServerConfiguration().getAppName();
		add(new Label("appName", Model.of(name != null && !name.isBlank() ? name : "ANTECEDENTES JURISPRUDENCIALES")));

		// logo rendered from the pjsf.png file packaged next to this class
		Image logo = new Image("logo", new PackageResourceReference(GlobalTopPanel.class, "pjsf.png"));
		add(logo);

		// global hamburger main menu
		MainMenu mainMenu = new MainMenu("mainMenu");
		
		
		//mainMenu.addLink(Model.of("Search"), "/search");
		
		mainMenu.addLink(Model.of("Portada"), "/home");

		if (getServerConfiguration().getDiscussionGroupsEnabled() || isRoot() || isAdmin()) {
			mainMenu.addTitle(Model.of("Grupos de discusión"));
			mainMenu.addLink(Model.of("Consultas"), "/discussion/queries");
			mainMenu.addLink(Model.of("Grupos"), "/discussion/groups");
		}

		if (isRoot() || isAdmin()) {

			// mainMenu.addLink(Model.of("Configuration"), "#");
			mainMenu.addTitle(Model.of("Reportes"));
			mainMenu.addLink(Model.of("Reportes"), "/reports?tab=usage");

			// mainMenu.addLink(Model.of("Nivel de uso diario global"),
			// "/reports?tab=usage");
			// mainMenu.addLink(Model.of("Nivel de uso diario por usuario"),
			// "/reports?tab=usage-users");
			// mainMenu.addLink(Model.of("Actividad por usuario"),
			// "/reports?tab=user-activity");
			// mainMenu.addLink(Model.of("Sesiones recientes"), "/reports?tab=visits");
			// mainMenu.addLink(Model.of("Registro de consultas"), "/reports?tab=queries");
			// mainMenu.addLink(Model.of("Evaluaciones"), "/reports?tab=queryfeedback");

		}

		if (isRoot() || isAdmin()) {
			mainMenu.addTitle(Model.of("Administración"));
			mainMenu.addLink(Model.of("Usuarios"), "/users");
			mainMenu.addLink(Model.of("Configuración Servidor"), "/serverconfig");
		}

		// mainMenu.addLink(Model.of("Configuration"), "#");
		add(mainMenu);

		add(new RecentQueriesTopPanel("recentQueriesTopPanel", getModel()));

		this.userGlobalTopPanel = new UserGlobalTopPanel("userGlobalTopPanel", getModel());
		add(this.userGlobalTopPanel);
	}

	protected boolean isAdmin() {
		return getUserDBService().isAdmin(getModel().getObject());
	}

	protected boolean isRoot() {
		return getUserDBService().isRoot(getModel().getObject());
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}

}
