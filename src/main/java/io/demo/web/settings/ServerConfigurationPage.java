package io.demo.web.settings;

import java.util.Optional;

import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.demo.web.page.DemoBasePage;
import io.demo.web.panel.SimpleHeaderPanel;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.breadcrumb.BreadCrumb;

/**
 * Page to edit the server configuration (root only).
 */
@org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation({ io.demo.model.Role.ROLE_ADMIN })
@MountPath("/serverconfig")
public class ServerConfigurationPage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(ServerConfigurationPage.class.getName());

	public ServerConfigurationPage() {
		this(new PageParameters());
	}

	public ServerConfigurationPage(PageParameters parameters) {
		super(parameters);
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {
		if (ouser.isEmpty())
			return false;
		UserDBService s = (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
		return s.isRoot(ouser.get()) || s.isAdmin(ouser.get());
		
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		add(new ServerConfigurationEditor("config"));
	}

	@Override
	protected Panel createHeaderPanel() {
		
		/**
		try {
			BreadCrumb<Void> bc = createBreadCrumb();
			bc.addElement(new io.wktui.nav.breadcrumb.BCElement(Model.of("configuración del servidor")));

			SimpleHeaderPanel ph = new SimpleHeaderPanel("page-header", getOptionalSessionUserModel());
			ph.setBreadCrumb(bc);
			return ph;

		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
		**/
		
		try {
			BreadCrumb<Void> bc = createBreadCrumb();
		//	bc.addElement(new BCElement(getLabel("security")));
			bc.addElement(new io.wktui.nav.breadcrumb.BCElement(getLabel("settings")));
			io.demo.web.panel.JumboPageHeaderPanel<Void> ph = new io.demo.web.panel.JumboPageHeaderPanel<Void>("page-header", null, getLabel("settings"));
			ph.setBreadCrumb(bc);
			ph.setIcon("fa-duotone fa-solid fa-hotel");
			ph.setHeaderCss("mb-0 pb-2 border-none");
			return ph;
			
		} catch (Exception e) {
			logger.error(e);
			return (new ErrorPanel("page-header", e));
			
		}
		
		
	}

	@Override
	protected void addListeners() {
	}
}
