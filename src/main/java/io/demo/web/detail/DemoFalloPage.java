package io.demo.web.detail;

import java.net.ConnectException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.protocol.http.servlet.ServletWebRequest;
import org.apache.wicket.request.cycle.RequestCycle;
import org.apache.wicket.request.http.WebRequest;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import com.giffing.wicket.spring.boot.context.scan.WicketHomePage;

import io.demo.Logger;
import io.demo.judicial.Sentencia;
import io.demo.model.Icons;
import io.demo.model.Query;
import io.demo.model.RAGSentencia;
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.model.dev.FalloDev;
import io.demo.model.RAGDocumento;
import io.demo.results.ResultsListPanel;
import io.demo.results.ResultsPanel;
import io.demo.service.LogVisitService;
import io.demo.service.ServiceLocator;
import io.demo.web.event.SearchEvent;
import io.demo.web.page.BasePage;
import io.demo.web.page.DemoBasePage;
import io.demo.web.panel.GlobalFooterPanel;
import io.demo.web.panel.GlobalTopPanel;
import io.demo.web.panel.ObjectModel;
import io.demo.web.panel.SimpleHeaderPanel;
import io.wktui.error.ErrorPanel;
import io.wktui.event.UIEvent;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.breadcrumb.HREFBCElement;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.menu.TitleMenuItem;
import io.wktui.nav.toolbar.AjaxButtonToolbarItem;
import io.wktui.nav.toolbar.BreadcrumbToolbarItem;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;
import io.wktui.nav.toolbar.DropDownPanelToolbarItem;
import io.wktui.nav.toolbar.LayoutToolbarItem;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;
import io.wktui.nav.toolbar.ToolbarItem.Align;
import jakarta.servlet.http.HttpServletRequest;
import wktui.base.DummyBlockPanel;
import wktui.base.InvisiblePanel;
import wktui.base.UIEventListener;

/**
 * Home page of the demo del buscador juridico kbee. No login required.
 *
 *
 * 
 * User cache de consultas -> yes/no, deshabilitar el cache de consultas de
 * LegalSearchService Limpiar cache de consultas -> boton ajax -> reset de cache
 * de consultas de LegalSearchService
 * 
 * Maximo de resultados -> 1, 2, 5, 10, 20 ,30 selector, para ser usado por
 * resultsPanel para mostrar solo los primeros N resultados Ordenar el resultset
 * por fecha (mas reciente primero) -> checkbox, para ser usado por resultsPanel
 * para ordenar el resultset antes de mostrarlo
 * 
 * 
 * 
 *
 *
 *
 *
 * kbee-solr-api │ ├── Ollama :11434 │ └── qwen3-embedding:0.6b │ ├── Solr │ └──
 * Qwen Reranker :8000 └── Qwen3-Reranker-4B
 * 
 * 
 * 
 * 
 * con batch_size=8.
 *
 *
 *
 *
 * 
 * 
 * ----------
 *
 *
 *
 *
 * Terminal 1 — Reranker: cd ~/eclipse-workspace/qwenn-reranker source
 * .venv/bin/activate python -m uvicorn app:app --host 127.0.0.1 --port 8001
 * 
 * 
 * Terminal 2 — comprobar: curl http://127.0.0.1:8001/health
 *
 *
 * 
 * ollama list
 *
 *
 *
 *
 *
 *
 *
 *
 * http://127.0.0.1:11434
 *
 * Qwen3-Embedding 0.6B │ ├── Ollama.app ├── :11434 ├── M4 Max / Metal └── 1024
 * dimensiones
 *
 *
 *
 *
 *
 *
 *
 *
 *
 *
 *
 * 
 * -----
 *
 *
 * Comandos que realmente necesitás recordar Terminal 1 — Reranker: cd
 * ~/eclipse-workspace/qwenn-reranker source .venv/bin/activate python -m
 * uvicorn app:app --host 127.0.0.1 --port 8001 Terminal 2 — comprobar: curl
 * http://127.0.0.1:8001/health Ollama: ollama list
 * 
 * 
 * 
 * 
 * 
 * Embedding → http://127.0.0.1:11434 Reranker → http://127.0.0.1:8001 Solr → tu
 * instancia habitual
 *
 * 
 * 
 * 
 */

@AuthorizeInstantiation({ "ROLE_USER" })
@MountPath("/fallo/${id}")
public class DemoFalloPage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DemoFalloPage.class.getName());

	private IModel<Sentencia> model;

	private WebMarkupContainer pageHeader;

	private WebMarkupContainer mainContainer;
	private WebMarkupContainer mainError;

	private WebMarkupContainer contentContainer;
	private WebMarkupContainer contentError;
	private WebMarkupContainer titleContainer;
	private Label title;
	private WebMarkupContainer subtitleContainer;
	private Label subtitle;
	private WebMarkupContainer metadataContainer;
	private Label metadata;
	private WebMarkupContainer textContainer;
	private Label text;

	private WebMarkupContainer sidebarContainer;
	private WebMarkupContainer sidebarError;
	private WebMarkupContainer sidebar;

	private GlobalFooterPanel footerPanel;

	private ContentHeaderPanel contentHeaderPanel;

	private WebMarkupContainer selectionPanel;
	private Panel internalMainPanel;

	/** toolbar dropdown panel, created lazily on first click */
	private Panel selectedPanel;

	/** sections panels, created lazily */
	private Map<FalloSectionType, Panel> panels = new EnumMap<FalloSectionType, Panel>(FalloSectionType.class);

	/** section currently displayed */
	private IModel<FalloSectionType> currentSection = Model.of(FalloSectionType.TEXTO);

	/** two panels layout, true -> one panel layout */
	private IModel<Boolean> onePanel = Model.of(Boolean.TRUE);

	private FalloLayoutToolbarItem layoutItem;

	private Exception errorException = null;

	public DemoFalloPage() {
		this(new PageParameters());
	}

	public DemoFalloPage(PageParameters parameters) {
		super(parameters);

		try {
			Long id = parameters.get("id").toOptionalLong();
			if (id != null) {
				Optional<Sentencia> o_s = getJudicialObjectService().getSentencia(id.toString());
				if (o_s.isPresent())
					this.model = new Model<Sentencia>(o_s.get());

			}
		} catch (Exception e) {
			logger.error(e);
			errorException = e;
		}
	}

	public DemoFalloPage(IModel<Sentencia> model) {
		super(new PageParameters());
		this.model = model;
		getPageParameters().set("id", model.getObject().getPjsfid());
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);
		addMain();
	}

	public IModel<Sentencia> getModel() {
		return model;
	}

	@Override
	protected void logVisit() {

		if (isVisitLogged())
			return;

		try {

			Optional<User> ou = getSessionUser();

			if (ou.isEmpty())
				return;

			LogVisitService logVisitService = (LogVisitService) ServiceLocator.getInstance().getBean(LogVisitService.class);

			org.apache.wicket.Session session = getSession();

			ServletWebRequest servletRequest = (ServletWebRequest) RequestCycle.get().getRequest();
			HttpServletRequest request = (HttpServletRequest) servletRequest.getContainerRequest();
			String userAgent = request.getHeader("User-Agent");

			logVisitService.logDocumentView(ou.get().getId(), (session != null ? session.getId() : null), userAgent, getModel().getObject().getPjsfid());

			this.setVisitLogged(true);

		} catch (Exception e) {
			logger.error(e);
		} finally {
			this.setVisitLogged(true);

		}
	}

	protected io.demo.model.db.service.ServerConfigurationDBService getConfigService() {
		return (io.demo.model.db.service.ServerConfigurationDBService) ServiceLocator.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class);
	}

	private void addMain() {

		try {

			mainContainer = new WebMarkupContainer("mainContainer");
			mainContainer.setOutputMarkupId(true);
			mainContainer.add(new AttributeModifier("class", new Model<String>() {
				private static final long serialVersionUID = 1L;

				@Override
				public String getObject() {
					return isOnePanel() ? "content-xxl onep text-xl" : "container-fluid twop";
				}
			}));
			add(mainContainer);

			if (model == null || model.getObject() == null) {

				StringBuilder sb = new StringBuilder();

				String base = getSettingsService().getBasePJSFUrl();

				if (getPageParameters().get("id").isNull()) {
					sb.append("No se encontró el fallo solicitado");
				} else {
					Long id = getPageParameters().get("id").toOptionalLong();
					sb.append("No se encontró el fallo solicitado. <br/>Puede intentar en el portal de Corte Suprema: <a href=\"" + base + id +"\" target=\"_blank\">" + base + id + "</a>");
				}

				throw new RuntimeException(sb.toString());
			}

			mainError = new WebMarkupContainer("mainError");
			mainError.setVisible(false);
			add(mainError);

			addContent();
			addSidebar();

		} catch (Exception e) {
			errorException = e;
			mainError = new ErrorPanel("mainError", errorException);
			mainError.setVisible(true);
			addOrReplace(mainError);
			mainContainer.setVisible(false);
		}
	}

	private void addSidebar() {

		try {
			sidebarContainer = new WebMarkupContainer("sidebarContainer") {
				private static final long serialVersionUID = 1L;

				@Override
				public boolean isVisible() {
					return !isOnePanel();
				}
			};
			mainContainer.add(sidebarContainer);

			sidebarError = new WebMarkupContainer("sidebarError");
			sidebarError.setVisible(false);
			sidebarContainer.add(sidebarError);

			sidebar = new SideBarPanel("sidebar", getModel(), currentSection);
			sidebarContainer.add(sidebar);

		} catch (Exception e) {
			errorException = e;
			sidebarError = new ErrorPanel("sidebarError", errorException);
			sidebarError.setVisible(true);
			sidebarContainer.addOrReplace(sidebarError);
			sidebarContainer.setVisible(true);
		}
	}
	

	private boolean isOnePanel() {
		return Boolean.TRUE.equals(onePanel.getObject());
	}

	

	private void addContent() {

		try {

			contentContainer = new WebMarkupContainer("contentContainer");
			mainContainer.add(contentContainer);

			contentContainer.setOutputMarkupId(true);
			contentContainer.add(new AttributeModifier("class", new Model<String>() {
				private static final long serialVersionUID = 1L;

				@Override
				public String getObject() {
					return isOnePanel() ? "  contentPanel col-xl-12 col-xxl-12 col-lg-12 col-md-12 col-sm-12 col-xs-12 mb-4" : "  contentPanel border-end col-xl-9 col-xxl-9 col-lg-9 col-md-9 col-sm-12 col-xs-12 mb-4";
				}
			}));

			contentHeaderPanel = new ContentHeaderPanel("contentHeader", getModel());
			contentContainer.add(contentHeaderPanel);

			// internalMainPanel = new InvisiblePanel("internalMainPanel");
			// contentContainer.addOrReplace(internalMainPanel);

			// empty slots, the panels are created lazily when selected
			for (FalloSectionType type : FalloSectionType.values()) {
				WebMarkupContainer slot = new WebMarkupContainer(type.getMarkupId());
				slot.setVisible(false);
				contentContainer.add(slot);
			}

			showSection(FalloSectionType.TEXTO);

			contentContainer.addOrReplace(new InvisiblePanel("contentContainerError"));
			contentContainer.addOrReplace(new InvisiblePanel("selectionPanel"));

		} catch (Exception e) {

			logger.error(e);

			contentContainer = new WebMarkupContainer("contentContainer");
			mainContainer.addOrReplace(contentContainer);
			contentContainer.addOrReplace(new InvisiblePanel("contentHeader"));
			for (FalloSectionType type : FalloSectionType.values()) {
				WebMarkupContainer slot = new WebMarkupContainer(type.getMarkupId());
				slot.setVisible(false);
				contentContainer.addOrReplace(slot);
			}
			contentContainer.addOrReplace(new InvisiblePanel("selectionPanel"));
			contentContainer.addOrReplace(new ErrorPanel("contentContainerError", e));

		}
	}

	private Panel createSectionPanel(FalloSectionType type) {
		String id = type.getMarkupId();
		switch (type) {
		case RESUMEN:
			return new FalloResumenPanel(id, getModel());
		case SUMARIOS:
			return new FalloSumariosPanel(id, getModel());
		case SUMARIOS_PJSF:
			return new FalloSumariosPJSFPanel(id, getModel());
		case INFO:
			return new FalloInfoPanel(id, getModel());
		case REFERENCIAS:
			return new FalloReferenciasPanel(id, getModel());
		// case CRITERIOS_JURIDICOS:
		// return new FalloCriteriosJuridicosPanel(id, getModel());
		// case FUNDAMENTOS:
		// return new FalloFundamentosPanel(id, getModel());
		// case RELACIONADOS:
		// return new FalloRelacionadosPanel(id, getModel());
		// case JURISPRUDENCIA_CONTRARIA:
		// return new FalloJurisprudenciaContrariaPanel(id, getModel());

		case VOTO_DISIDENCIA:
			return new FalloVotoDisidenciaPanel(id, getModel());

		case TEXTO:
		default:
			return new FalloTextPanel(id, getModel());
		}
	}

	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		Role role = ouser.get().getRole();

		if (role == null)
			return false;

		return true;

	}

	@Override
	public void addListeners() {

		add(new io.wktui.event.WicketEventListener<SectionAjaxEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(SectionAjaxEvent event) {
				logger.debug(event.toString());
				DemoFalloPage.this.onSectionSelected(event.getSection(), event.getTarget());
			}

			@Override
			public boolean handle(UIEvent event) {
				return event instanceof SectionAjaxEvent;
			}
		});

		add(new io.wktui.event.WicketEventListener<SelectedAjaxEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(SelectedAjaxEvent event) {
				logger.debug(event.toString());
				// DemoFalloPage.this.onSectionSelected(event.getSection(), event.getTarget());
			}

			@Override
			public boolean handle(UIEvent event) {
				return event instanceof SelectedAjaxEvent;
			}
		});

	}

	protected void initHeaderPanel() {
		try {
			Panel panel = createHeaderPanel();
			if (panel == null)
				pageHeader = new InvisiblePanel("page-header");
			else
				pageHeader = panel;

			addOrReplace(pageHeader);

		} catch (Exception e) {
			logger.error(e);
			addOrReplace(new ErrorPanel("page-header", e));
		}
	}

	protected Panel createHeaderPanel() {
		try {

			List<ToolbarItem> items = new ArrayList<ToolbarItem>();

			// LEFT ------
			BreadCrumb<Void> bc = createBreadCrumb();
			BreadcrumbToolbarItem breadcrumbToolbarItem = new BreadcrumbToolbarItem("item", bc);
			breadcrumbToolbarItem.setAlign(Align.TOP_LEFT);
			items.add(breadcrumbToolbarItem);

			// RIGHT ------

			// Selected panel dropdown, created lazily on first click

			// fixed list of results, received from the page that opened this one
			final Optional<FalloResults> results = FalloResults.get();

			if (results.isPresent()) {

				FalloResults r = results.get();

				DropDownPanelToolbarItem<Sentencia> selected = new DropDownPanelToolbarItem<Sentencia>("item", getModel(), Align.TOP_RIGHT) {
					private static final long serialVersionUID = 1L;

					@Override
					protected Panel createPanel(String id) {
						// created only once, kept in the page
						if (selectedPanel == null)
							selectedPanel = new ResultsListPanel<RAGDocumento>(id, r.getItems(), r.getQuery(), false);
						return selectedPanel;
					}
				};

				selected.setAlign(Align.TOP_RIGHT);
				selected.setIconCss(Icons.ObjectList);
				items.add(selected);
			}

			// View one - two panels

			layoutItem = new FalloLayoutToolbarItem("item", onePanel) {
				private static final long serialVersionUID = 1L;

				@Override
				protected void onCick(AjaxRequestTarget target) {
					DemoFalloPage.this.onLayoutToggle(target);
				}
			};
			layoutItem.setAlign(Align.TOP_RIGHT);
			items.add(layoutItem);

			/**
			 * AjaxButtonToolbarItem<FalloDev> share = new
			 * AjaxButtonToolbarItem<FalloDev>("item") { private static final long
			 * serialVersionUID = 1L;
			 * 
			 * @Override protected void onCick(AjaxRequestTarget target) { }
			 * 
			 * 
			 *           protected String getButtonCss() { return "btn btn-sm
			 *           btn-outline-neutral mt-1 ms-1 me-1"; } };
			 * 
			 *           share.setIconCss("fal fa-share"); share.setAlign(Align.TOP_RIGHT);
			 *           items.add(share);
			 **/

			// Sections

			items.add(new FalloSectionsDropDownMenu("item", getModel(), Align.TOP_RIGHT));

			Toolbar tb = new FalloToolbar("page-header", getModel(), items);

			// SimpleHeaderPanel ph = new SimpleHeaderPanel("page-header",
			// getOptionalSessionUserModel());
			// ph.setBreadCrumb(bc);

			return tb;

		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
	}

	private void showInternalPanel(String id) {

	}

	/**
	 * Shows the panel of the section (creating it the first time) and hides the
	 * others.
	 */
	private void showSection(FalloSectionType selected) {

		Panel p = panels.get(selected);

		if (p == null) {
			p = createSectionPanel(selected);
			panels.put(selected, p);
			contentContainer.addOrReplace(p);
		}

		for (Map.Entry<FalloSectionType, Panel> e : panels.entrySet())
			e.getValue().setVisible(e.getKey() == selected);

		currentSection.setObject(selected);
	}

	protected void onSectionSelected(FalloSectionType selected, AjaxRequestTarget target) {
		showSection(selected);
		target.add(contentContainer);
		if (!isOnePanel())
			target.add(sidebar);
	}

	protected void onLayoutToggle(AjaxRequestTarget target) {
		onePanel.setObject(!isOnePanel());
		layoutItem.refresh(target);
		target.add(mainContainer);
	}
	/**
	 * 
	 * private Optional<String> getSessionId() { try { if
	 * (org.apache.wicket.Session.exists()) return Optional.of(
	 * org.apache.wicket.Session.get().getId() ); } catch (Exception e) {
	 * logger.debug("no wicket session available"); } return Optional.empty(); }
	 **/

}
