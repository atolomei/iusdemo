package io.demo.web.home;

import org.apache.wicket.markup.html.panel.Panel;

/**
 * Container of the {@link GeneralSearchFormEditor}. The "Semántica" / "Léxica"
 * tabs are disabled (commented out below) while the single form is tested.
 */
public class SearchFormContainerPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private final GeneralSearchFormEditor editor;

	public SearchFormContainerPanel(String id) {
		super(id);
		setOutputMarkupId(true);
		this.editor = new GeneralSearchFormEditor("general");
	}

	public GeneralSearchFormEditor getEditor() {
		return editor;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();
		add(editor);
	}
}

/* --- tabs version, disabled ---

public class SearchFormContainerPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private final SearchFormSemanticEditor semanticEditor;
	private SearchFormLexicalEditor lexicalEditor;

	private boolean lexicalSelected = false;

	private WebMarkupContainer semanticWrapper;
	private WebMarkupContainer lexicalWrapper;

	public SearchFormContainerPanel(String id) {
		super(id);
		setOutputMarkupId(true);
		this.semanticEditor = new SearchFormSemanticEditor("semantic");
	}

	/ ** the semantic search form (always available) * /
	public SearchFormSemanticEditor getSemanticEditor() {
		return semanticEditor;
	}

	/ ** the lexical search form, null until its tab was clicked * /
	public SearchFormLexicalEditor getLexicalEditor() {
		return lexicalEditor;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		semanticWrapper = new WebMarkupContainer("semanticWrapper") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !lexicalSelected;
			}
		};
		semanticWrapper.setOutputMarkupPlaceholderTag(true);
		semanticWrapper.add(semanticEditor);
		add(semanticWrapper);

		lexicalWrapper = new WebMarkupContainer("lexicalWrapper") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return lexicalSelected;
			}
		};
		lexicalWrapper.setOutputMarkupPlaceholderTag(true);
		lexicalWrapper.add(new InvisiblePanel("lexical"));
		add(lexicalWrapper);

		add(new AjaxLink<Void>("semanticTab") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				lexicalSelected = false;
				target.add(SearchFormContainerPanel.this);
			}
		}.add(AttributeModifier.append("class", () -> lexicalSelected ? "" : "active")));

		add(new AjaxLink<Void>("lexicalTab") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				if (lexicalEditor == null) {
					lexicalEditor = new SearchFormLexicalEditor("lexical");
					lexicalWrapper.addOrReplace(lexicalEditor);
				}
				lexicalSelected = true;
				target.add(SearchFormContainerPanel.this);
			}
		}.add(AttributeModifier.append("class", () -> lexicalSelected ? "active" : "")));
	}
}

--- */
