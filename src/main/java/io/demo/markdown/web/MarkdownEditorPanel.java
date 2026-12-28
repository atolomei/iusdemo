package io.demo.markdown.web;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.behavior.AttributeAppender;
import org.apache.wicket.markup.head.CssHeaderItem;
import org.apache.wicket.markup.head.IHeaderResponse;
import org.apache.wicket.markup.head.JavaScriptHeaderItem;
import org.apache.wicket.markup.head.OnDomReadyHeaderItem;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.FormComponentPanel;
import org.apache.wicket.markup.html.form.TextArea;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.resource.CssResourceReference;
import org.apache.wicket.request.resource.JavaScriptResourceReference;
import org.apache.wicket.request.resource.ResourceReference;

import wktui.base.InvisiblePanel;

/**
 * Reusable Markdown editor (Milkdown/Crepe) bound to an {@code IModel<String>}.
 * <p>
 * Markdown is the only format that is submitted and persisted. The inner
 * {@link TextArea} is the submitted field: in visual mode the JS adapter keeps it
 * in sync (also right before every Wicket Ajax call and every form submit); in
 * source mode the textarea itself is the editor. Without JavaScript the textarea
 * still works as a plain Markdown field.
 * <p>
 * The bundle is a build-time artifact (see {@code src/main/frontend/markdown-editor})
 * served as a package resource; Node is never needed at runtime.
 * 
 * 
 * links must open in new tab, and the editor must be able to insert Markdown links to content references
 * how to insert a reference to a content from KBEE Server
 * 
 */
public class MarkdownEditorPanel extends FormComponentPanel<String> {

	private static final long serialVersionUID = 1L;

	private WebMarkupContainer menu;
	
	
	public void setMenu(WebMarkupContainer menu) {
		this.menu = menu;
	}
	
	public WebMarkupContainer getMenu() {
		return menu;
	}
	
	
	public static final ResourceReference JS = new JavaScriptResourceReference(MarkdownEditorPanel.class,
			"res/kbee-markdown-editor.js");

	public static final ResourceReference CSS = new CssResourceReference(MarkdownEditorPanel.class,
			"res/kbee-markdown-editor.css");

	private final MarkdownEditorSettings settings;

	private TextArea<String> textarea;

	public MarkdownEditorPanel(String id, IModel<String> model) {
		this(id, model, MarkdownEditorSettings.defaults());
	}

	public MarkdownEditorPanel(String id, IModel<String> model, MarkdownEditorSettings settings) {
		super(id, model);
		this.settings = (settings == null) ? MarkdownEditorSettings.defaults() : settings;
		setOutputMarkupId(true);
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();
		add(AttributeAppender.append("class", "kbee-md-editor"));
		add(new WebMarkupContainer("modeToolbar").setVisible(settings.isModeToolbar() && settings.getHeader() == null));
	
		
		boolean structured = settings.hasHeaderUser();
		WebMarkupContainer header = new WebMarkupContainer("header");
		header.setVisible(structured || settings.getHeader() != null);
		header.add(AttributeAppender.append("class", structured ? "kbee-md-header-user" : ""));
		header.add(new org.apache.wicket.markup.html.image.Image("headerImage",
				io.demo.web.panel.UserGlobalTopPanel.avatarFor(settings.getHeaderAvatarKey())).setVisible(structured));
		WebMarkupContainer textBlock = new WebMarkupContainer("headerTextBlock");
		textBlock.setVisible(structured);
		textBlock.add(new Label("headerName", settings.getHeaderName()));
		textBlock.add(new Label("headerTimestamp", settings.getHeaderTimestamp() == null ? "" : settings.getHeaderTimestamp()));
		header.add(textBlock);
		// fallback: single-line text
		header.add(new Label("headerText", settings.getHeader() == null ? "" : settings.getHeader())
				.setVisible(!structured));
	
		
		if (menu != null) {
			menu.setOutputMarkupId(true);
			header.add(menu);
		} else {
			header.add(new InvisiblePanel("menu"));
		}
						
		add(header);
		
		
		
		this.textarea = new TextArea<>("textarea", Model.of("")) {
			private static final long serialVersionUID = 1L;

			@Override
			protected boolean shouldTrimInput() {
				// Leading/trailing whitespace is significant in Markdown.
				return false;
			}
		};
		this.textarea.setOutputMarkupId(true);
		this.textarea.setLabel(getLabel());
		add(this.textarea);
	}

	@Override
	protected void onBeforeRender() {
		// Raw input (e.g. after a validation error) wins over the model when rendering.
		this.textarea.setModelObject(getModelObject());
		super.onBeforeRender();
	}

	@Override
	public void convertInput() {
		setConvertedInput(normalize(this.textarea.getConvertedInput()));
	}

	/** Browsers submit CRLF; Markdown is stored with LF only. */
	static String normalize(String markdown) {
		if (markdown == null)
			return null;
		return markdown.replace("\r\n", "\n").replace('\r', '\n');
	}

	public MarkdownEditorSettings getSettings() {
		return settings;
	}

	public TextArea<String> getTextArea() {
		return textarea;
	}

	public String getTextAreaMarkupId() {
		return textarea.getMarkupId();
	}

	protected boolean isEffectivelyReadOnly() {
		return settings.isReadOnly() || !isEnabledInHierarchy();
	}

	@Override
	public void renderHead(IHeaderResponse response) {
		super.renderHead(response);
		response.render(CssHeaderItem.forReference(CSS));
		response.render(JavaScriptHeaderItem.forReference(JS));
		response.render(OnDomReadyHeaderItem.forScript(getInitScript()));
	}

	/** Script that creates (or re-creates after Ajax) the JS editor. */
	String getInitScript() {
		String options = "{\"id\":" + JsonStrings.quote(getMarkupId()) //
				+ ",\"textareaId\":" + JsonStrings.quote(getTextAreaMarkupId()) //
				+ ",\"mode\":" + JsonStrings.quote(settings.getMode().js()) //
				+ ",\"readOnly\":" + isEffectivelyReadOnly() //
				+ ",\"placeholder\":" + JsonStrings.quote(settings.getPlaceholder()) //
				+ ",\"features\":" + settings.featuresJson() + "}";
		return "KbeeMarkdownEditor.initialize(" + options + ").catch(function(e){console.error(e);});";
	}

	// ---------------------------------------------------------------- Ajax API

	/** Replaces the whole content (model and browser). */
	public void setMarkdown(AjaxRequestTarget target, String markdown) {
		String value = normalize(markdown == null ? "" : markdown);
		setModelObject(value);
		clearInput();
		textarea.clearInput();
		textarea.setModelObject(value);
		target.appendJavaScript(call("setMarkdown", JsonStrings.quote(value)));
	}

	/** Inserts Markdown at the current selection; the model is updated on submit. */
	public void insertMarkdown(AjaxRequestTarget target, String markdown) {
		target.appendJavaScript(call("insertMarkdown", JsonStrings.quote(normalize(markdown == null ? "" : markdown))));
	}

	/**
	 * Inserts {@code [title](kbee-content:id)} at the current selection.
	 *
	 * @throws IllegalArgumentException if the id is invalid
	 */
	public void insertContentReference(AjaxRequestTarget target, String contentId, String title) {
		if (!KbeeContentReference.isValidId(contentId))
			throw new IllegalArgumentException("Invalid content id");
		target.appendJavaScript(call("insertContentReference", JsonStrings.quote(contentId), JsonStrings.quote(title)));
	}

	public void setReadOnly(AjaxRequestTarget target, boolean readOnly) {
		settings.setReadOnly(readOnly);
		target.appendJavaScript(call("setReadOnly", String.valueOf(isEffectivelyReadOnly())));
	}

	public void setMode(AjaxRequestTarget target, MarkdownEditorSettings.Mode mode) {
		settings.setMode(mode);
		target.appendJavaScript(call("setMode", JsonStrings.quote(settings.getMode().js())));
	}

	/** Builds a guarded call; arguments must already be JSON-encoded. */
	String call(String function, String... jsonArgs) {
		StringBuilder sb = new StringBuilder("try{KbeeMarkdownEditor.").append(function).append('(')
				.append(JsonStrings.quote(getMarkupId()));
		for (String a : jsonArgs)
			sb.append(',').append(a);
		sb.append(").catch(function(e){console.error(e);});}catch(e){console.error(e);}");
		return sb.toString();
	}
}
