package io.demo.web.panel;

import java.util.Optional;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.model.IModel;

import io.demo.discussion.model.DiscussionGroup;
import io.demo.model.User;
import wktui.base.InvisiblePanel;
import wktui.base.ModelPanel;

/**
 * Generic list item: title (html allowed) plus an optional contextual menu.
 * Same layout as UserListItemPanel, but not bound to a DB object.
 */
public abstract class DiscussionListItemPanel<T> extends ModelPanel<T> {

	private static final long serialVersionUID = 1L;

	public DiscussionListItemPanel(String id, IModel<T> model) {
		super(id, model);
		setOutputMarkupId(true);
	}

	public boolean isDiscussionGroupMemberSessionUser(DiscussionGroup g) {
		boolean discussionGroupAdminSessionUser = Boolean.valueOf(g.getMembers().stream().filter(u -> u.getLocalId().equals(getSessionUser().get().getId())).findAny().isPresent());
		return discussionGroupAdminSessionUser;
	}

	
	public boolean isDiscussionGroupAdminSessionUser(DiscussionGroup g) {
		boolean discussionGroupAdminSessionUser = Boolean.valueOf(g.getAdministrators().stream().filter(u -> u.getLocalId().equals(getSessionUser().get().getId())).findAny().isPresent());
		return discussionGroupAdminSessionUser;
	}
	
	private IModel<User> sessionUserModel;

	
	public void onDetach() {
		super.onDetach();
		if (sessionUserModel != null)
			sessionUserModel.detach();
	}
	
	public Optional<User> getSessionUser() {

		if (sessionUserModel != null)
			return Optional.of(sessionUserModel.getObject());

		Optional<User> o_user = io.demo.web.WebSessionUser.get();

		if (o_user.isEmpty())
			return Optional.empty();

		sessionUserModel = new ObjectModel<User>(o_user.get());
		
		return Optional.of(sessionUserModel.getObject());
	}

	public IModel<User> getSessionUserModel() {
		if (getSessionUser().isEmpty())
			return null;
		return this.sessionUserModel;
	}

	
	public abstract String getIconCss();
	public String getIconTitle() {return null;}

	
	@Override
	public void onInitialize() {
		super.onInitialize();

		Link<T> link = new Link<T>("link", getModel()) {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				DiscussionListItemPanel.this.onClick();
			}

			@Override
			public boolean isEnabled() {
				return DiscussionListItemPanel.this.isClickable();
			}
		};
		add(link);

		Label label = new Label("label", getTitle());
		label.setEscapeModelStrings(false);
		link.add(label);

		

		WebMarkupContainer icon = new WebMarkupContainer("icon");
		
		//"text-primary fa-duotone fa-solid fa-circle-user"
		
		if (getIconCss()!=null) {
		
			String iconTitle = getIconTitle();
			icon.add( new org.apache.wicket.AttributeModifier("class", getIconCss()));

			if (iconTitle!=null)
			icon.add( new org.apache.wicket.AttributeModifier("title", iconTitle));
			
			
		}
		else  
			icon.setVisible(false);

		add(icon);
		
		
		WebMarkupContainer menu = getMenu("menu");
		if (menu == null)
			menu = new InvisiblePanel("menu");
		add(menu);
	}

	/** title of the item (html allowed) */
	public abstract IModel<String> getTitle();

	protected void onClick() {
	}

	protected boolean isClickable() {
		return true;
	}

	protected WebMarkupContainer getMenu(String id) {
		return null;
	}
}
