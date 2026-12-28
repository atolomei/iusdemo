package io.demo.web.settings;

import java.util.List;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.CheckBox;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextArea;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.PropertyModel;

import io.demo.Logger;
import io.demo.model.ServerConfiguration;
import io.demo.model.User;
import io.demo.model.db.service.ServerConfigurationDBService;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.demo.web.page.BasePage;
import wktui.base.BasePanel;

/**
 * Editor of the {@link ServerConfiguration}. Only the root user can edit.
 */
public class ServerConfigurationEditor extends BasePanel {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(ServerConfigurationEditor.class.getName());


	private String llmDefault;

	
	private String defaultPassword;
	private String organization;
	private String name;
	private String tagline;
	private String analytics;
	private String matomo;
	private io.demo.results.ReasoningEffortOption reasoningEffortDefault = io.demo.results.ReasoningEffortOption.MEDIUM;
	private io.demo.results.DateRange dateRangeDefault = io.demo.results.DateRange.getDefault();
	private java.util.HashMap<String, Boolean> flags = new java.util.HashMap<String, Boolean>();

	private	 Boolean discussionGroupsEnabled = Boolean.FALSE;
	
	private final List<String> llms = java.util.Arrays.asList("qwen", "openai", "claude", "deepseek");
	
	
	public Boolean getDiscussionGroupsEnabled() {
		return discussionGroupsEnabled;
	}

	public void setDiscussionGroupsEnabled(Boolean discussionGroupsEnabled) {
		this.discussionGroupsEnabled = discussionGroupsEnabled;
	}

	private static final String[] PROPS = {"useExternalUrl", "showResumen", "showInformacion", "showVotoDisidencia",
			"showReferencias", "showSumarios", "showSumariosPJSF" };

	private static String adminName(String p) {
		return "admin" + Character.toUpperCase(p.charAt(0)) + p.substring(1);
	}

	private boolean editing = false;

	private WebMarkupContainer container;
	private Label messageLabel;
	private Label errorLabel;

	public ServerConfigurationEditor(String id) {
		super(id);
	}
	

	
	@Override
	public void onInitialize() {
		super.onInitialize();

		loadValues();

		final boolean editable = isRoot() || isAdmin();

		container = new WebMarkupContainer("container");
		container.setOutputMarkupId(true);
		add(container);

		AjaxLink<Void> edit = new AjaxLink<Void>("edit") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editing = true;
				messageLabel.setDefaultModelObject("");
				errorLabel.setDefaultModelObject("");
				target.add(container);
			}

			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(editable && !editing);
			}
		};
		container.add(edit);

		Form<Void> form = new Form<Void>("form") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isEnabled() {
				return editing && editable;
			}
		};
		container.add(form);

		for (String p : PROPS) {
			CheckBox cb = new CheckBox(p, new PropertyModel<Boolean>(this, "flags." + p));
			cb.setEnabled(editable);
			form.add(cb);
			String ap = adminName(p);
			CheckBox acb = new CheckBox(ap, new PropertyModel<Boolean>(this, "flags." + ap));
			acb.setEnabled(editable);
			form.add(acb);
		}

		
		CheckBox dge = new CheckBox("discussionGroupsEnabled", new PropertyModel<Boolean>(this, "discussionGroupsEnabled"));
		dge.setEnabled(editable);
		form.add(dge);
		
		
		TextField<String> nameField = new TextField<String>("name", new PropertyModel<String>(this, "name"));
		nameField.setEnabled(editable);
		form.add(nameField);

		//TextField<String> taglineField = new TextField<String>("tagline", new PropertyModel<String>(this, "tagline"));
		//taglineField.setEnabled(editable);
		//form.add(taglineField);


		TextField<String> organizationField = new TextField<String>("organization", new PropertyModel<String>(this, "organization"));
		organizationField.setEnabled(editable);
		form.add(organizationField);
		
		TextField<String> defaultPwdField = new TextField<String>("defaultPassword", new PropertyModel<String>(this, "defaultPassword"));
		defaultPwdField.setEnabled(editable);
		form.add(defaultPwdField);
	
		
		

		org.apache.wicket.markup.html.form.DropDownChoice<io.demo.results.ReasoningEffortOption> effortField = new org.apache.wicket.markup.html.form.DropDownChoice<io.demo.results.ReasoningEffortOption>(
				"reasoningEffortDefault", new PropertyModel<io.demo.results.ReasoningEffortOption>(this, "reasoningEffortDefault"),
				java.util.Arrays.asList(io.demo.results.ReasoningEffortOption.values()),
				new org.apache.wicket.markup.html.form.ChoiceRenderer<io.demo.results.ReasoningEffortOption>("label"));
		effortField.setNullValid(false);
		effortField.setEnabled(editable);
		form.add(effortField);

		org.apache.wicket.markup.html.form.DropDownChoice<io.demo.results.DateRange> dateRangeField = new org.apache.wicket.markup.html.form.DropDownChoice<io.demo.results.DateRange>(
				"dateRangeDefault", new PropertyModel<io.demo.results.DateRange>(this, "dateRangeDefault"),
				java.util.Arrays.asList(io.demo.results.DateRange.values()),
				new org.apache.wicket.markup.html.form.ChoiceRenderer<io.demo.results.DateRange>("label"));
		dateRangeField.setNullValid(false);
		dateRangeField.setEnabled(editable);
		form.add(dateRangeField);

		org.apache.wicket.markup.html.form.DropDownChoice<String> llmField = new org.apache.wicket.markup.html.form.DropDownChoice<String>(
				"llmDefault", new PropertyModel<String>(this, "llmDefault"), llms);
		llmField.setNullValid(false);
		llmField.setEnabled(editable);
		form.add(llmField);

		TextArea<String> analyticsArea = new TextArea<String>("analytics", new PropertyModel<String>(this, "analytics"));
		analyticsArea.setEnabled(editable);
		form.add(analyticsArea);

		TextArea<String> matomoArea = new TextArea<String>("matomo", new PropertyModel<String>(this, "matomo"));
		matomoArea.setEnabled(editable);
		form.add(matomoArea);

		AjaxButton save = new AjaxButton("save") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				onSave(target);
			}

			@Override
			protected void onError(AjaxRequestTarget target) {
				target.add(container);
			}

			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(editing && editable);
			}
		};
		form.add(save);

		AjaxButton cancel = new AjaxButton("cancel") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				onCancel(target);
			}

			@Override
			protected void onError(AjaxRequestTarget target) {
				onCancel(target);
			}

			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(editing && editable);
			}
		};
		cancel.setDefaultFormProcessing(false);
		form.add(cancel);

		messageLabel = new Label("message", Model.of("")) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(!getDefaultModelObjectAsString().isEmpty());
			}
		};
		messageLabel.setOutputMarkupPlaceholderTag(true);
		container.add(messageLabel);

		errorLabel = new Label("error", Model.of("")) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(!getDefaultModelObjectAsString().isEmpty());
			}
		};
		errorLabel.setOutputMarkupPlaceholderTag(true);
		container.add(errorLabel);

		WebMarkupContainer readOnly = new WebMarkupContainer("readonly");
		readOnly.setVisible(!editable);
		container.add(readOnly);
	}

	protected void onSave(AjaxRequestTarget target) {
		messageLabel.setDefaultModelObject("");
		errorLabel.setDefaultModelObject("");
		try {
			User user = getSessionUser();
			if (user == null || !(isRoot() || isAdmin()))
				throw new IllegalStateException("Sólo el usuario root o administradores pueden modificar la configuración");

			ServerConfiguration cfgFlags = new ServerConfiguration();
			
			cfgFlags.setReasoningEffortDefault(reasoningEffortDefault != null ? reasoningEffortDefault.getKey() : null);
			cfgFlags.setDateRangeDefault(dateRangeDefault != null ? dateRangeDefault.getKey() : null);
			
			for (String p : PROPS) {
				org.apache.wicket.core.util.lang.PropertyResolver.setValue(p, cfgFlags, flags.get(p), null);
				String ap = adminName(p);
				org.apache.wicket.core.util.lang.PropertyResolver.setValue(ap, cfgFlags, flags.get(ap), null);
			}
			
			getDBService().saveConfiguration(name, organization, tagline, analytics, matomo, defaultPassword, user, cfgFlags, llmDefault);
			messageLabel.setDefaultModelObject("La configuración fue guardada.");
			editing = false;

		} catch (Exception e) {
			logger.error(e);
			errorLabel.setDefaultModelObject("Error al guardar la configuración: " + e.getMessage());
		}
		target.add(container);
	}

	protected void onCancel(AjaxRequestTarget target) {
		messageLabel.setDefaultModelObject("");
		errorLabel.setDefaultModelObject("");
		editing = false;
		loadValues();
		target.add(container);
	}

	private void loadValues() {
		ServerConfiguration c = getDBService().getConfiguration().orElse(null);
		if (c != null) {
			
			 this.discussionGroupsEnabled = c.getDiscussionGroupsEnabled();
			 this.llmDefault = c.getLlmDefault();
			 
			 
			this.defaultPassword = c.getDefaultPassword();
			name = c.getName();
			tagline = c.getTagline();
			analytics = c.getAnalytics();
			matomo = c.getMatomo();
			organization = c.getOrganization();
			reasoningEffortDefault = io.demo.results.ReasoningEffortOption.fromKey(c.getReasoningEffortDefault());
			dateRangeDefault = io.demo.results.DateRange.fromKey(c.getDateRangeDefault());
		}
		ServerConfiguration src = c != null ? c : new ServerConfiguration();
		flags.clear();
		for (String p : PROPS) {
			flags.put(p, (Boolean) org.apache.wicket.core.util.lang.PropertyResolver.getValue(p, src));
			String ap = adminName(p);
			flags.put(ap, (Boolean) org.apache.wicket.core.util.lang.PropertyResolver.getValue(ap, src));
		}
	}

	protected User getSessionUser() {
		if (getPage() instanceof BasePage)
			return ((BasePage) getPage()).getSessionUser().orElse(null);
		return null;
	}

	protected boolean isRoot() {
		User u = getSessionUser();
		return u != null && getUserDBService().isRoot(u);
	}

	protected boolean isAdmin() {
		User u = getSessionUser();
		return u != null && getUserDBService().isAdmin(u);
	}
	
	protected ServerConfigurationDBService getDBService() {
		return (ServerConfigurationDBService) ServiceLocator.getInstance().getBean(ServerConfigurationDBService.class);
	}

	protected UserDBService getUserDBService() {
		return (UserDBService) ServiceLocator.getInstance().getBean(UserDBService.class);
	}
}
