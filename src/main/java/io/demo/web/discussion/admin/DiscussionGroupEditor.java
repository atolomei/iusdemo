package io.demo.web.discussion.admin;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.model.util.ListModel;

import io.demo.Logger;
import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.model.DiscussionUser;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.service.ServiceLocator;
import io.demo.web.home.ObjectEditor;
import io.wktui.error.SimpleAlertRow;
import io.wktui.form.Form;
import io.wktui.form.FormState;
import io.wktui.form.button.EditButtons;
import io.wktui.form.field.ChoiceField;
import io.wktui.form.field.StaticTextField;
import io.wktui.form.field.TextAreaField;
import io.wktui.form.field.TextField;
import wktui.base.InvisiblePanel;

/**
 * Editor of a {@link DiscussionGroup}: name, description, status (active or
 * not) and administrators (read only for the moment).
 */
public class DiscussionGroupEditor extends ObjectEditor<DiscussionGroup> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(DiscussionGroupEditor.class.getName());

	private TextField<String> nameField;
	private TextAreaField<String> descriptionField;
	private ChoiceField<Boolean> activeField;

	public DiscussionGroupEditor(String id, IModel<DiscussionGroup> model) {
		super(id, model);
	}

	public boolean hasWritePermission() {

		Optional<User> ouser = getSessionUser();

		if (ouser.isEmpty())
			return false;

	 
		if (isRoot() || isAdmin())
			return true;
		
	 	return getModelObject().getAdministrators().stream().filter(u -> u.getLocalId().equals(ouser.get().getId())).findAny().isPresent();
		
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new InvisiblePanel("error"));

		Form<DiscussionGroup> form = new Form<DiscussionGroup>("groupForm", getModel());
		add(form);
		setForm(form);

		this.nameField = new TextField<String>("name", new PropertyModel<String>(getModel(), "name"), getLabel("name"));
		this.descriptionField = new TextAreaField<String>("description", new PropertyModel<String>(getModel(), "description"), getLabel("description"), 6);

		this.activeField = new ChoiceField<Boolean>("active", new PropertyModel<Boolean>(getModel(), "active"), getLabel("active")) {
			private static final long serialVersionUID = 1L;

			@Override
			public IModel<List<Boolean>> getChoices() {
				return new ListModel<Boolean>(b_list);
			}

			@Override
			protected String getDisplayValue(Boolean value) {
				if (value == null)
					return null;
				return value.booleanValue() ? DiscussionGroupEditor.this.getLabel("active-yes").getObject() : DiscussionGroupEditor.this.getLabel("active-no").getObject();
			}
		};

		/**
		 * // read only (for the moment) this.administratorsField = new
		 * StaticTextField<String>("administrators", new Model<String>() { private
		 * static final long serialVersionUID = 1L;
		 * 
		 * @Override public String getObject() { return
		 *           DiscussionGroupEditor.this.getAdministratorsStr(); } },
		 *           getLabel("administrators"));
		 **/
		form.add(this.nameField);
		form.add(this.descriptionField);
		form.add(this.activeField);
		// form.add(this.administratorsField);

		form.setFormState(FormState.VIEW);

		EditButtons<DiscussionGroup> buttons = new EditButtons<DiscussionGroup>("buttons", form, getModel()) {

			private static final long serialVersionUID = 1L;

			public void onEdit(AjaxRequestTarget target) {
				DiscussionGroupEditor.this.onEdit(target);
			}

			public void onCancel(AjaxRequestTarget target) {
				DiscussionGroupEditor.this.onCancel(target);
			}

			public void onSave(AjaxRequestTarget target) {
				DiscussionGroupEditor.this.onSave(target);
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

		if (hasWritePermission())
			add(new DiscussionGroupUsersPanel("administrators", getModel(), DiscussionGroupUsersPanel.Mode.ADMINISTRATORS));
		else
			add(new InvisiblePanel("administrators"));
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

			DiscussionGroup saved = getAteneoDataService().saveDiscussionGroup(getModelObject());
			getModel().setObject(saved);
			getForm().updateReload();

		} catch (Exception e) {
			addOrReplace(new SimpleAlertRow<Void>("error", e));
			logger.error(e);
		}
		target.add(this);
	}

	protected String getAdministratorsStr() {
		DiscussionGroup g = getModel().getObject();
		if (g == null || g.getAdministrators() == null || g.getAdministrators().isEmpty())
			return "";
		return g.getAdministrators().stream().map(DiscussionUser::getDisplayName).collect(Collectors.joining(", "));
	}

	protected DiscussionDataService getAteneoDataService() {
		return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	}
}
