package io.demo.web.search;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;

import io.demo.search.model.Facet;
import io.demo.search.ui.SearchContext;
import wktui.base.ModelPanel;

/**
 * Multi value selector for LIST facets. Also used for THESAURUS facets until a
 * detailed form is defined. Hidden if the facet has no values.
 */
public class ListFacetPanel extends ModelPanel<Facet> {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;
	private final String facetName;
	private final FacetValuesPanel values;

	/** true while the filter form is open */
	private boolean editing = false;
	private boolean failed = false;
	private String text;

	public ListFacetPanel(String id, IModel<Facet> model, SearchContext context) {
		super(id, model);
		this.context = context;
		this.facetName = model.getObject().getName();
		this.values = new FacetValuesPanel("values", model, context, SearchContext.FACET_LIMIT, false);
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		add(new Label("label", () -> getModel().getObject().getLabel()));

		add(new AjaxLink<Void>("search") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editing = true;
				text = context.getFacetFilter(facetName);
				target.add(ListFacetPanel.this);
			}

			@Override
			public boolean isVisible() {
				// a full list means the server probably has more values; with an active
				// filter the text can still be changed
				boolean more = ListFacetPanel.this.getModel().getObject().getValues().size() >= SearchContext.FACET_LIMIT;
				return !editing && context.isLexical() && (more || context.getFacetFilter(facetName) != null);
			}
		});

		// ACTIVE FILTER
		WebMarkupContainer active = new WebMarkupContainer("active") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return context.getFacetFilter(facetName) != null;
			}
		};
		add(active);
		active.add(new Label("filterText", () -> context.getFacetFilter(facetName)));
		active.add(new AjaxLink<Void>("remove") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				filter(null, target);
			}
		});

		// FILTER FORM
		Form<Void> form = new Form<Void>("form") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return editing;
			}
		};
		add(form);
		form.add(new TextField<String>("text", new PropertyModel<String>(this, "text")));
		form.add(new AjaxButton("find", form) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				filter(text, target);
			}
		});
		form.add(new AjaxLink<Void>("cancel") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editing = false;
				failed = false;
				form.clearInput();
				target.add(ListFacetPanel.this);
			}
		});

		add(new WebMarkupContainer("error") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return failed;
			}
		});

		add(new WebMarkupContainer("noMatches") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return context.getFacetFilter(facetName) != null && ListFacetPanel.this.getModel().getObject().getValues().isEmpty();
			}
		});

		add(values);
	}

	/** filters the values of this facet, only this panel is refreshed */
	private void filter(String value, AjaxRequestTarget target) {
		failed = !context.setFacetFilter(facetName, value);
		if (!failed)
			editing = false;
		target.add(this);
	}

	@Override
	public boolean isVisible() {
		return values.hasItems() || context.getFacetFilter(facetName) != null;
	}
}
