package io.demo.web.user;

import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;

import io.demo.Logger;
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.demo.web.home.ObjectEditor;
import io.demo.web.page.BasePage;
import io.wktui.error.SimpleAlertRow;
import io.wktui.form.Form;
import io.wktui.form.FormState;
import io.wktui.form.button.EditButtons;
import io.wktui.form.field.BooleanField;
import wktui.base.InvisiblePanel;

/**
 * Editor of the notification preferences of a {@link User}
 * ({@code responseNotifications}).
 */
public class UserNotificationsEditor extends ObjectEditor<User> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(UserNotificationsEditor.class.getName());

	private BooleanField responseNotificationsField;

	public UserNotificationsEditor(String id, IModel<User> model) {
		super(id, model);
	}

	public boolean hasWritePermission() {

		Optional<User> ouser = getSessionUser();

		if (ouser.isEmpty())
			return false;

		if (ouser.get().getId().equals(getModel().getObject().getId()))
			return true;

		Role role = ouser.get().getRole();
		return role == Role.SYSADMIN || role == Role.ADMIN;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new InvisiblePanel("error"));

		Form<User> form = new Form<User>("notificationsForm", getModel());
		add(form);
		setForm(form);

		form.setFormState(FormState.VIEW);

		this.responseNotificationsField = new BooleanField("responseNotifications", new PropertyModel<Boolean>(getModel(), "responseNotifications"), getLabel("responseNotifications"));

		form.add(responseNotificationsField);

		EditButtons<User> buttons = new EditButtons<User>("buttons", form, getModel()) {

			private static final long serialVersionUID = 1L;

			public void onEdit(AjaxRequestTarget target) {
				UserNotificationsEditor.this.onEdit(target);
			}

			public void onCancel(AjaxRequestTarget target) {
				UserNotificationsEditor.this.onCancel(target);
			}

			public void onSave(AjaxRequestTarget target) {
				UserNotificationsEditor.this.onSave(target);
			}

			protected String getSaveClass() {
				return "btn btn-primary btn-sm";
			}

			protected String getCancelClass() {
				return "btn btn-sm btn-outline-primary";
			}

			@Override
			public boolean isVisible() {
				if (!hasWritePermission())
					return false;
				return getForm().getFormState() == FormState.EDIT;
			}
		};

		form.add(buttons);
	}

	public void onEdit(AjaxRequestTarget target) {
		super.edit(target);
	}

	protected void onCancel(AjaxRequestTarget target) {
		super.cancel(target);
	}

	protected void onSave(AjaxRequestTarget target) {

		try {
			updateModel();
			getForm().setFormState(FormState.VIEW);
			submit(target);

			getUserDBService().save(getModelObject(), getSessionUser().orElse(null));
			getForm().updateReload();

		} catch (Exception e) {
			addOrReplace(new SimpleAlertRow<Void>("error", e));
			logger.error(e);
		}
		target.add(this);
	}

	protected Optional<User> getSessionUser() {
		if (getPage() instanceof BasePage)
			return ((BasePage) getPage()).getSessionUser();
		return Optional.empty();
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}
}
