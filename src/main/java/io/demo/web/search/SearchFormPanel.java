package io.demo.web.search;

import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.search.ui.SearchContext;

/** Form that specifies the initial query (free text). More forms can be added here. */
public class SearchFormPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;
	private String text;

	public SearchFormPanel(String id, SearchContext context) {
		super(id);
		this.context = context;
		this.text = context.getQuery().getText();
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		Form<Void> form = new Form<Void>("form") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit() {
				context.newSearch(text == null || text.isBlank() ? null : text.trim());
			}
		};

		IModel<String> m = new IModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return text;
			}

			@Override
			public void setObject(String o) {
				text = o;
			}
		};
		form.add(new TextField<String>("text", m));
		add(form);
	}
}
