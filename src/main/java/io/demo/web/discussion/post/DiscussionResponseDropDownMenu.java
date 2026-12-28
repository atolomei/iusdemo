package io.demo.web.discussion.post;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;

import io.demo.discussion.model.DiscussionResponse;
import io.demo.model.social.model.ContentSocialSummary;
import io.demo.model.social.service.ContentSocialService;
import io.demo.service.ServiceLocator;
import io.wktui.nav.menu.AjaxLinkMenuItem;
import io.wktui.nav.menu.MenuItemFactory;
import io.wktui.nav.menu.MenuItemPanel;
import io.wktui.nav.toolbar.DropDownMenuToolbarItem;

/**
 * Dropdown with the actions of a response, shown at the right end of the top bar
 * of each response. Selecting an item fires a
 * {@link DiscussionResponseActionEvent}; the page checks the permissions again.
 */
public class DiscussionResponseDropDownMenu extends DropDownMenuToolbarItem<DiscussionResponse> {

	private static final long serialVersionUID = 1L;

	private final String userId;
	/** group admin, application admin or root */
	private final boolean canModerate;
	/** moderators or the author of the response */
	private final boolean canDelete;

	public DiscussionResponseDropDownMenu(String id, IModel<DiscussionResponse> model, String userId, boolean canModerate, boolean canDelete) {
		super(id, model, Model.of(""), Align.TOP_RIGHT);
		this.userId = userId;
		this.canModerate = canModerate;
		this.canDelete = canDelete;
		setIconCss("fal fa-ellipsis-vertical");
		setMenuAlignEnd(true);
	}

	private ContentSocialSummary summary() {
		return ((ContentSocialService) ServiceLocator.getInstance().getBean(ContentSocialService.class)).getSummary(getModel().getObject().getKbeeid(), userId);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		if (userId != null)
			addAction(DiscussionResponseActionEvent.Action.TOGGLE_UPVOTE, new LoadableDetachableModel<String>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected String load() {
					return summary().isUpvotedByCurrentUser() ? "Quitar voto" : "Votar";
				}
			});

		if (canModerate) {
			addAction(DiscussionResponseActionEvent.Action.TOGGLE_HIGHLIGHT, new LoadableDetachableModel<String>() {
				private static final long serialVersionUID = 1L;

				@Override
				protected String load() {
					return summary().isHighlightedByAdmin() ? "Quitar destacado" : "Destacar";
				}
			});
			addAction(DiscussionResponseActionEvent.Action.MARK_INAPPROPRIATE, Model.of("Marcar como no apropiado"));
		}

		if (userId != null)
			addAction(DiscussionResponseActionEvent.Action.REPORT, Model.of("Reportar como no apropiado"));

		if (canDelete)
			addAction(DiscussionResponseActionEvent.Action.DELETE, Model.of("Eliminar"));
	}

	private void addAction(final DiscussionResponseActionEvent.Action action, final IModel<String> label) {
		addItem(new MenuItemFactory<DiscussionResponse>() {
			private static final long serialVersionUID = 1L;

			@Override
			public MenuItemPanel<DiscussionResponse> getItem(String id) {
				return new AjaxLinkMenuItem<DiscussionResponse>(id, getModel()) {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						fire(new DiscussionResponseActionEvent(action, getModel().getObject().getKbeeid(), target));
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
