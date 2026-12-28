package io.demo.web.user;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;
import org.apache.wicket.model.util.ListModel;

import io.demo.Logger;
import io.demo.model.Role;
import io.demo.model.User;
import io.demo.model.UserPreferences;
import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.model.catalog.TipoDocumento;
import io.demo.model.db.service.UserPreferencesDBService;
import io.demo.model.db.service.UserSelectionsDBService;
import io.demo.results.DateRange;
import io.demo.service.JudicialCatalogService;
import io.demo.service.ServiceLocator;
import io.demo.web.home.GeneralSearchFormEditor.SearchType;
import io.demo.web.home.ObjectEditor;
import io.wktui.error.SimpleAlertRow;
import io.wktui.form.Form;
import io.wktui.form.FormState;
import io.wktui.form.button.EditButtons;
import io.wktui.form.field.ChoiceField;
import wktui.base.InvisiblePanel;

/**
 * Editor of the {@link UserPreferences} of a {@link User}: LLM and default
 * values of the search form selectors.
 */
public class UserPreferencesEditor extends ObjectEditor<User> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(UserPreferencesEditor.class.getName());

	/** option "no preference", the key is not stored */
	private static final String NONE = "default";

	/** html value of the "Todos" options, whose id is "" (read as null by Wicket) */
	private static final String TODOS_VALUE = "_todos";

	/** preferences that replace the user's previous selections when saved */
	private static final String[] SEARCH_KEYS = { UserPreferences.SEARCH_TYPE, UserPreferences.DATE_RANGE, UserPreferences.MATERIA, UserPreferences.JUEZ, UserPreferences.TIPO };

	private String llm = NONE;
	private String searchType = NONE;
	private String dateRange = NONE;
	private String materia = NONE;
	private String juez = NONE;
	private String tipo = NONE;

	public UserPreferencesEditor(String id, IModel<User> model) {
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

		Form<User> form = new Form<User>("preferencesForm", getModel());
		add(form);
		setForm(form);

		loadValues();

		Map<String, String> llms = options();
		llms.put("openai", "openai");
		llms.put("qwen", "qwen");

		Map<String, String> searchTypes = options();
		for (SearchType t : SearchType.values())
			searchTypes.put(t.name(), t.getLabel());

		Map<String, String> dateRanges = options();
		for (DateRange r : DateRange.values())
			dateRanges.put(r.getKey(), r.getLabel());

		Map<String, String> materias = options();
		for (Materia m : getCatalogService().getMaterias())
			materias.put(m.getId(), m.getLabel());

		Map<String, String> jueces = options();
		for (Juez j : getCatalogService().getJueces())
			jueces.put(j.getId(), j.getApellidoNombre());

		Map<String, String> tipos = options();
		for (TipoDocumento t : getCatalogService().getTiposDocumento())
			tipos.put(t.getId(), t.getLabel());

		addChoice(form, "llm", llm, llms);
		addChoice(form, "searchType", searchType, searchTypes);
		addChoice(form, "dateRange", dateRange, dateRanges);
		addChoice(form, "materia", materia, materias);
		addChoice(form, "juez", juez, jueces);
		addChoice(form, "tipo", tipo, tipos);

		form.setFormState(FormState.VIEW);

		EditButtons<User> buttons = new EditButtons<User>("buttons", form, getModel()) {

			private static final long serialVersionUID = 1L;

			public void onEdit(AjaxRequestTarget target) {
				UserPreferencesEditor.this.onEdit(target);
			}

			public void onCancel(AjaxRequestTarget target) {
				UserPreferencesEditor.this.onCancel(target);
			}

			public void onSave(AjaxRequestTarget target) {
				UserPreferencesEditor.this.onSave(target);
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
		loadValues();
		super.cancel(target);
	}

	protected void onSave(AjaxRequestTarget target) {

		try {
			updateModel();

			User user = getModelObject();
			UserPreferences preferences = getUserPreferencesDBService().getOrCreate(user);

			Map<String, String> previous = new HashMap<>(preferences.getPreferences());
			Map<String, String> values = new HashMap<>(previous);
			put(values, UserPreferences.LLM, llm);
			put(values, UserPreferences.SEARCH_TYPE, searchType);
			put(values, UserPreferences.DATE_RANGE, dateRange);
			put(values, UserPreferences.MATERIA, materia);
			put(values, UserPreferences.JUEZ, juez);
			put(values, UserPreferences.TIPO, tipo);

			preferences.setPreferences(values);
			getUserPreferencesDBService().save(preferences, getSessionUser().orElse(user));

			// otherwise the previous selections would keep hiding the new preferences
			UserSelectionsDBService selections = getUserSelectionsDBService();
			for (String key : SEARCH_KEYS)
				if (previous.containsKey(key) || values.containsKey(key))
					selections.set(user, key, null);

			submit(target);

		} catch (Exception e) {
			addOrReplace(new SimpleAlertRow<Void>("error", e));
			logger.error(e);
		}
		target.add(this);
	}

	private void loadValues() {
		Map<String, String> values = getUserPreferencesDBService().getByUser(getModelObject()).map(UserPreferences::getPreferences).orElseGet(HashMap::new);
		llm = values.getOrDefault(UserPreferences.LLM, NONE);
		searchType = values.getOrDefault(UserPreferences.SEARCH_TYPE, NONE);
		dateRange = values.getOrDefault(UserPreferences.DATE_RANGE, NONE);
		materia = values.getOrDefault(UserPreferences.MATERIA, NONE);
		juez = values.getOrDefault(UserPreferences.JUEZ, NONE);
		tipo = values.getOrDefault(UserPreferences.TIPO, NONE);
	}

	private void put(Map<String, String> values, String key, String value) {
		if (value == null || NONE.equals(value))
			values.remove(key);
		else
			values.put(key, value);
	}

	/** value -> label, starting with the "no preference" option */
	private Map<String, String> options() {
		Map<String, String> map = new LinkedHashMap<>();
		map.put(NONE, getLabel("systemDefault").getObject());
		return map;
	}

	private void addChoice(Form<User> form, String id, String current, Map<String, String> options) {

		// a stored value is kept even if the catalog does not have it (e.g. not loaded yet)
		options.putIfAbsent(current, getLabel("notAvailable").getObject());

		form.add(new ChoiceField<String>(id, new PropertyModel<String>(this, id), getLabel(id)) {
			private static final long serialVersionUID = 1L;

			@Override
			public IModel<List<String>> getChoices() {
				return new ListModel<String>(new ArrayList<String>(options.keySet()));
			}

			@Override
			protected String getDisplayValue(String value) {
				return options.get(value);
			}

			@Override
			protected String getIdValue(String value) {
				return (value != null && value.isEmpty()) ? TODOS_VALUE : value;
			}
		});
	}

	private JudicialCatalogService getCatalogService() {
		return (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
	}

	private UserPreferencesDBService getUserPreferencesDBService() {
		return (UserPreferencesDBService) ServiceLocator.getInstance().getBean(UserPreferencesDBService.class);
	}

	private UserSelectionsDBService getUserSelectionsDBService() {
		return (UserSelectionsDBService) ServiceLocator.getInstance().getBean(UserSelectionsDBService.class);
	}
}
