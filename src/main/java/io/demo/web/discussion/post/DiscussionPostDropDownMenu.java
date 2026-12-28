package io.demo.web.discussion.post;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;

 
import io.demo.discussion.model.Discussion;
import io.demo.discussion.model.DiscussionStatus;
import io.demo.model.social.service.ContentSocialService;
import io.demo.service.ServiceLocator;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.menu.SeparatorMenuItem;
import io.wktui.nav.menu.TitleMenuItem;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Dropdown with the actions of a discussion post. Selecting an item fires a
 * {@link DiscussionPostActionEvent}; the page checks the permissions again and
 * executes the action.
 */
public class DiscussionPostDropDownMenu extends DropDownMenuToolbarItem<Discussion> {

	private static final long serialVersionUID = 1L;

	private final String userId;
	/** group admin, application admin or root */
	private final boolean canModerate;
	/** moderators or the author of the post */
	private final boolean canDelete;

	public DiscussionPostDropDownMenu(String id, IModel<Discussion> model, String userId, boolean canModerate, boolean canDelete, Align align) {
		super(id, model, Model.of("Acciones"), align);
		this.userId = userId;
		this.canModerate = canModerate;
		this.canDelete = canDelete;
		setMenuAlignEnd(true);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		addItem(new io.wktui.nav.menu.MenuItemFactory<Discussion>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Discussion> getItem(String id) {
				return new TitleMenuItem<Discussion>(id) {
					private static final long serialVersionUID = 1L;

					@Override
					public IModel<String> getLabel() {
						return Model.of("Consulta") ;//getLabel("discussionPost");
					}
				};
			}
		});
		
		if (canModerate)
			addAction(DiscussionPostActionEvent.Action.TOGGLE_STATUS, new LoadableDetachableModel<String>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected String load() {
					Discussion d = getModel().getObject();
					return d != null && d.getStatus() == DiscussionStatus.CLOSED ? "Reabrir" : "Cerrar";
				}
			});

		if (userId != null) {
			addAction(DiscussionPostActionEvent.Action.TOGGLE_UPVOTE, new LoadableDetachableModel<String>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected String load() {
					Discussion d = getModel().getObject();
					boolean upvoted = d != null && ((ContentSocialService) ServiceLocator.getInstance().getBean(ContentSocialService.class)).getSummary(d.getKbeeid(), userId).isUpvotedByCurrentUser();
					return upvoted ? "Quitar voto" : "Votar";
				}
			});
			addAction(DiscussionPostActionEvent.Action.REPORT, Model.of("Reportar como inapropiado"));
		}

		if (canModerate || canDelete) {
			addItem(new MenuItemFactory<Discussion>() {
				private static final long serialVersionUID = 1L;

				@Override
				public MenuItemPanel<Discussion> getItem(String id) {
					return new SeparatorMenuItem<Discussion>(id) {
						private static final long serialVersionUID = 1L;
					};
				}
			});
		}

		if (canDelete)
			addAction(DiscussionPostActionEvent.Action.DELETE, Model.of("Eliminar"));

		if (canModerate)
			addAction(DiscussionPostActionEvent.Action.MARK_DUPLICATE, Model.of("Marcar como duplicado"));
	}

	private void addAction(final DiscussionPostActionEvent.Action action, final IModel<String> label) {
		addItem(new MenuItemFactory<Discussion>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<Discussion> getItem(String id) {
				return new AjaxLinkMenuItem<Discussion>(id, getModel()) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						fire(new DiscussionPostActionEvent(action, target));
					}

					@Override
					public IModel<String> getLabel() {
						return label;
					}
				};
			}
		});
	}
}
