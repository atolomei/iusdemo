package io.demo.markdown.web;

import java.util.Optional;

import org.apache.wicket.Component;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LambdaModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.Logger;
import io.demo.model.User;
import io.demo.model.db.service.UserDBService;
import io.demo.service.ServiceLocator;
import io.demo.web.page.DemoBasePage;
import io.wktui.error.ErrorPanel;
import io.wktui.nav.breadcrumb.BreadCrumb;

/**
 * Development page for {@link MarkdownEditorPanel} (admin only).
 */
@org.apache.wicket.authroles.authorization.strategies.role.annotations.AuthorizeInstantiation({ io.demo.model.Role.ROLE_ADMIN })
@MountPath("/dev/markdown-editor")
public class MarkdownEditorDemoPage extends DemoBasePage {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(MarkdownEditorDemoPage.class.getName());

	static final String DEMO_REFERENCE_ID = "LEY-26994-ART-1";
	static final String DEMO_REFERENCE_TITLE = "Código Civil y Comercial, art. 1";

	private final IModel<String> mainModel = Model.of(MarkdownDemoStore.getMain());
	private final IModel<String> notesModel = Model.of(MarkdownDemoStore.getNotes());
	private final IModel<String> statusModel = Model.of("");

	private Form<Void> form;
	private MarkdownEditorPanel mainEditor;
	private MarkdownEditorPanel notesEditor;
	private WebMarkupContainer exported;
	private Label status;

	public MarkdownEditorDemoPage() {
		this(new PageParameters());
	}

	public MarkdownEditorDemoPage(PageParameters parameters) {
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
		addDemoComponents(this);
	}

	/** Builds the demo content. */
	private void addDemoComponents(org.apache.wicket.MarkupContainer container) {
		form = new Form<>("form");
		form.setOutputMarkupId(true);
		container.add(form);

		mainEditor = new MarkdownEditorPanel("mainEditor", mainModel,
				MarkdownEditorSettings.defaults().setPlaceholder("Redacte el documento…"));
		mainEditor.setLabel(Model.of("Documento"));
		form.add(mainEditor);

		notesEditor = new MarkdownEditorPanel("notesEditor", notesModel, MarkdownEditorSettings.defaults()
				.setMode(MarkdownEditorSettings.Mode.SOURCE).setTable(false).setBlockEdit(false)
				.setPlaceholder("Notas…"));
		notesEditor.setLabel(Model.of("Notas"));
		form.add(notesEditor);

		form.add(new AjaxButton("save") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				MarkdownDemoStore.save(mainModel.getObject(), notesModel.getObject());
				statusModel.setObject("Guardado en memoria.");
				target.add(exported, status);
			}
		});

		form.add(new AjaxLink<Void>("reload") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				mainModel.setObject(MarkdownDemoStore.getMain());
				notesModel.setObject(MarkdownDemoStore.getNotes());
				mainEditor.clearInput();
				notesEditor.clearInput();
				mainEditor.getTextArea().clearInput();
				notesEditor.getTextArea().clearInput();
				statusModel.setObject("Recargado desde memoria (editores re-renderizados por Ajax).");
				target.add(form, status);
			}
		});

		form.add(new AjaxLink<Void>("replace") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				mainEditor.setMarkdown(target, MarkdownDemoStore.REPLACEMENT_DOCUMENT);
				statusModel.setObject("Contenido reemplazado por Ajax (sin guardar).");
				target.add(status);
			}
		});

		form.add(new AjaxLink<Void>("insertRef") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				mainEditor.insertContentReference(target, DEMO_REFERENCE_ID, DEMO_REFERENCE_TITLE);
				statusModel.setObject("Referencia insertada en la posición del cursor.");
				target.add(status);
			}
		});

		form.add(new AjaxLink<Void>("toggleReadOnly") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				boolean ro = !mainEditor.getSettings().isReadOnly();
				mainEditor.setReadOnly(target, ro);
				statusModel.setObject(ro ? "Documento en solo lectura." : "Documento editable.");
				target.add(status);
			}
		});

		form.add(new AjaxLink<Void>("resetStore") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				MarkdownDemoStore.reset();
				statusModel.setObject("Memoria restablecida al ejemplo (use Recargar).");
				target.add(exported, status);
			}
		});

		status = new Label("status", statusModel);
		status.setOutputMarkupId(true);
		container.add(status);

		exported = new WebMarkupContainer("exported");
		exported.setOutputMarkupId(true);
		// Label escapes the model by default: the Markdown is shown as text.
		exported.add(new Label("exportedMain", LambdaModel.of(MarkdownDemoStore::getMain)));
		exported.add(new Label("exportedNotes", LambdaModel.of(MarkdownDemoStore::getNotes)));
		container.add(exported);
	}

	MarkdownEditorPanel getMainEditor() {
		return mainEditor;
	}

	MarkdownEditorPanel getNotesEditor() {
		return notesEditor;
	}

	Component getExported() {
		return exported;
	}

	@Override
	protected Panel createHeaderPanel() {
		try {
			BreadCrumb<Void> bc = createBreadCrumb();
			bc.addElement(new io.wktui.nav.breadcrumb.BCElement(Model.of("Editor Markdown (demo)")));
			io.demo.web.panel.JumboPageHeaderPanel<Void> ph = new io.demo.web.panel.JumboPageHeaderPanel<Void>(
					"page-header", null, Model.of("Editor Markdown (demo)"));
			ph.setBreadCrumb(bc);
			ph.setIcon("fa-duotone fa-solid fa-pen-nib");
			ph.setHeaderCss("mb-0 pb-2 border-none");
			return ph;
		} catch (Exception e) {
			logger.error(e);
			return new ErrorPanel("page-header", e);
		}
	}

	@Override
	protected void addListeners() {
	}
}
