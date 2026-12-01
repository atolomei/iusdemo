package io.demo.web.search;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.basic.MultiLineLabel;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;

import io.demo.search.model.DocumentView;
import io.demo.search.ui.SearchContext;

/** Detail of the selected hit, populated with {@code SearchService.getDocument(id)}. */
public class DocumentDetailPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;

	public DocumentDetailPanel(String id, SearchContext context) {
		super(id);
		this.context = context;
	}

	@Override
	public boolean isVisible() {
		return context.getSelectedId() != null;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		add(new Label("title", () -> doc() != null ? doc().getTitle() : ""));
		add(new Label("date", () -> doc() != null && doc().getDate() != null ? doc().getDate().toString() : ""));
		add(new MultiLineLabel("body", () -> doc() != null ? doc().getBody() : ""));

		add(new ListView<String>("props", () -> doc() != null ? new java.util.ArrayList<>(doc().getProperties().keySet()) : new java.util.ArrayList<String>()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<String> item) {
				String k = item.getModelObject();
				item.add(new Label("key", k));
				item.add(new Label("value", doc().getProperties().get(k)));
			}
		});

		add(new Link<Void>("close") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				context.clearSelection();
			}
		});
	}

	private DocumentView doc() {
		return context.getSelectedDocument();
	}
}
