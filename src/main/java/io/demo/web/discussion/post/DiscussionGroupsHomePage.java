package io.demo.web.discussion.post;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.User;
import io.demo.service.ServiceLocator;
import io.wktui.event.UIEvent;
import io.wktui.nav.breadcrumb.BCElement;
import io.wktui.nav.breadcrumb.BreadCrumb;
import io.wktui.nav.toolbar.ToolbarItem;

/**
 * Discussion groups of the user (left) and the messages of the selected group
 * (right).
 *
 * The header has the breadcrumb on the left and the view mode (one panel / two
 * panels) on the right.
 * 
 * 
 * Una persona fue sobreseida en una causa sobre estafa, la denuncia se originó
 * en un sumario administrativo (es empleada pública) y siguió en sede penal,
 * realmente fue una falsa denuncia, sobreseida en ambas sedes. El
 * sobreseimiento en penal fue en septiembre de 2010, entonces, para denunciar
 * penalmente por falsa denuncia, ¿desde cuando comenzó a correr la
 * prescripción? ¿desde que se realizó la denuncia o desde que salió el
 * sobreseimiento?
 * 
 * Y esta es una pregunta de civil, pero está relacionada con la primera: para
 * accionar por el mismo hecho por daño moral, ¿desde cuando comienza a correr
 * la prescripción?, ¿desde la denuncia o desde el sobreseimiento en sede penal?
 * 
 * Espero respuesta, gracias
 * 
 * 
 * 
 */
@AuthorizeInstantiation({ "ROLE_USER" })
@MountPath("/discussion/queries")
public class DiscussionGroupsHomePage extends DiscussionMessagesBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionGroupsHomePage.class.getName());

	/** true -> only the messages panel, false -> groups and messages panels */
	private final IModel<Boolean> onePanel = Model.of(Boolean.FALSE);

	private WebMarkupContainer mainContainer;
	private WebMarkupContainer groupsContainer;
	private WebMarkupContainer messagesContainer;
	private DiscussionGroupsContainer groupsPanel;
	private PostsContainer messagesPanel;
	private DiscussionLayoutToolbarItem layoutItem;

	public DiscussionGroupsHomePage() {
		this(new PageParameters());
	}

	public DiscussionGroupsHomePage(PageParameters parameters) {
		super(parameters);
	}

	@Override
	public boolean canAccess(Optional<User> ouser) {

		if (ouser.isEmpty())
			return false;

		if (!getServerConfiguration().getDiscussionGroupsEnabled()) {
			return (isRoot(ouser)) || isAdmin(ouser);
		}

		return ouser.get().getRole() != null;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		String username = getSessionUser().map(User::getUsername).orElse(null);

		mainContainer = new WebMarkupContainer("mainContainer");
		mainContainer.setOutputMarkupId(true);
		mainContainer.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isOnePanel() ? "content-xxl onep" : "container-fluid twop";
			}
		}));
		add(mainContainer);

		groupsContainer = new WebMarkupContainer("groupsContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !isOnePanel();
			}
		};
		groupsContainer.add(new AttributeModifier("class", Model.of("sidepanel border-end col-xl-3 col-xxl-3 col-lg-3 col-md-3 col-sm-12 col-xs-12 mb-4")));
		mainContainer.add(groupsContainer);

		List<DiscussionGroup> groups = getDiscussionGroupsDataService().getUserGroups(username);

		groups.sort((g1, g2) -> g1.getName().compareToIgnoreCase(g2.getName()));

		List<String> ids = new ArrayList<String>();
		groups.forEach(g -> ids.add(g.getKbeeid()));

		groupsPanel = new DiscussionGroupsContainer("groupsPanel", groups);
		groupsContainer.add(groupsPanel);

		messagesContainer = new WebMarkupContainer("messagesContainer");
		messagesContainer.setOutputMarkupId(true);
		messagesContainer.add(new AttributeModifier("class", new Model<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isOnePanel() ? "contentPanel col-xl-12 col-xxl-12 col-lg-12 col-md-12 col-sm-12 col-xs-12 mb-4" : "contentPanel col-xl-9 col-xxl-9 col-lg-9 col-md-9 col-sm-12 col-xs-12 mb-4";
			}
		}));
		mainContainer.add(messagesContainer);

		messagesPanel = new PostsContainer("messagesPanel", ids, null);
		messagesPanel.setUserId(getUserKbeeId());
		messagesContainer.add(messagesPanel);
	}

	/**
	 * KBEE id of the session user (local id derived from the username until users
	 * are managed by the server)
	 */
	private String getUserKbeeId() {
		Optional<User> su = getSessionUser();
		if (su.isEmpty() || su.get().getUsername() == null)
			return null;
		io.demo.discussion.model.DiscussionUser u = getDiscussionGroupsDataService().resolveUser(su.get().getUsername(), su.get().getDisplayname());
		if (u != null && u.getKbeeid() != null && !u.getKbeeid().isBlank())
			return u.getKbeeid();
		return "local-" + su.get().getUsername().toLowerCase();
	}

	private boolean isOnePanel() {
		return Boolean.TRUE.equals(onePanel.getObject());
	}

	@Override
	protected void fillBreadCrumb(BreadCrumb<Void> bc) {
		bc.addElement(new BCElement(getLabel("messages")));
	}

	@Override
	protected List<ToolbarItem> getHeaderRightItems() {
		List<ToolbarItem> items = new ArrayList<ToolbarItem>();
		layoutItem = new DiscussionLayoutToolbarItem("item", onePanel) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onCick(AjaxRequestTarget target) {
				DiscussionGroupsHomePage.this.onLayoutToggle(target);
			}
		};
		items.add(layoutItem);
		return items;
	}

	protected void onLayoutToggle(AjaxRequestTarget target) {
		onePanel.setObject(!isOnePanel());
		layoutItem.refresh(target);
		target.add(mainContainer);
	}

	protected void onGroupSelected(String groupId, AjaxRequestTarget target) {
		messagesPanel.setGroup(groupId);
		target.add(messagesContainer);
	}

	@Override
	protected void addListeners() {

		add(new io.wktui.event.WicketEventListener<DiscussionGroupSelectEvent>() {
			private static final long serialVersionUID = 1L;

			@Override
			public void onEvent(DiscussionGroupSelectEvent event) {
				logger.debug(event.toString());
				DiscussionGroupsHomePage.this.onGroupSelected(event.getGroupId(), event.getTarget());
			}

			@Override
			public boolean handle(UIEvent event) {
				return event instanceof DiscussionGroupSelectEvent;
			}
		});
	}

}
