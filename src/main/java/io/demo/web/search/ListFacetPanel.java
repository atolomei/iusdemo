package io.demo.web.search;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.search.model.Facet;
import io.demo.search.model.FacetValue;
import io.demo.search.ui.SearchContext;

/**
 * Multi value selector for LIST facets. Also used for THESAURUS facets until a
 * detailed form is defined. A value search form is shown when the list is large.
 */
public class ListFacetPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private static final int COLLAPSED_SIZE = 8;
	private static final int LARGE_LIST = 12;
	private static final int SEARCH_MAX = 30;

	private final SearchContext context;
	private final String facetName;

	private String valueText;
	private boolean expanded = false;

	public ListFacetPanel(String id, IModel<Facet> model, SearchContext context) {
		super(id, model);
		this.context = context;
		this.facetName = model.getObject().getName();
	}

	@SuppressWarnings("unchecked")
	private Facet getFacet() {
		return ((IModel<Facet>) getDefaultModel()).getObject();
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		add(new Label("label", () -> getFacet().getLabel()));

		add(new Link<Void>("clear") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				valueText = null;
				context.clearFacet(facetName);
			}

			@Override
			public boolean isVisible() {
				return !context.getQuery().getValues(facetName).isEmpty();
			}
		});

		WebMarkupContainer searchBox = new WebMarkupContainer("searchBox") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				Facet f = getFacet();
				return f.isLargeList() || f.getValues().size() > LARGE_LIST;
			}
		};
		Form<Void> form = new Form<Void>("form");
		form.add(new TextField<String>("text", new IModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return valueText;
			}

			@Override
			public void setObject(String o) {
				valueText = o;
			}
		}));
		searchBox.add(form);
		add(searchBox);

		add(new ListView<FacetValue>("values", () -> displayedValues()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<FacetValue> item) {
				FacetValue v = item.getModelObject();
				boolean sel = context.isSelected(facetName, v.getKey());
				Link<Void> l = new Link<Void>("toggle") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						context.toggleValue(facetName, v.getKey());
					}
				};
				l.add(new Label("check", sel ? "☑" : "☐"));
				l.add(new Label("name", v.getLabel()));
				item.add(l);
				item.add(new Label("count", v.getCount() > 0 ? String.valueOf(v.getCount()) : ""));
				if (sel)
					item.add(AttributeModifier.append("class", "fw-bold"));
			}
		});

		add(new Link<Void>("more") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				expanded = !expanded;
			}

			@Override
			public boolean isVisible() {
				return isBlank(valueText) && getFacet().getValues().size() > COLLAPSED_SIZE;
			}
		}.add(new Label("moreLabel", () -> expanded ? "ver menos" : "ver todos")));
	}

	/** selected values first, then the visible ones (searched or collapsed list) */
	private List<FacetValue> displayedValues() {

		Map<String, FacetValue> out = new LinkedHashMap<>();
		Facet f = getFacet();

		List<FacetValue> source;
		if (!isBlank(valueText)) {
			source = context.getService().searchFacetValues(facetName, valueText.trim(), SEARCH_MAX);
		} else {
			source = f.getValues();
		}

		for (String key : context.getQuery().getValues(facetName)) {
			FacetValue found = null;
			for (FacetValue v : f.getValues())
				if (v.getKey().equals(key))
					found = v;
			out.put(key, found != null ? found : new FacetValue(key, key, 0));
		}

		int limit = (isBlank(valueText) && !expanded) ? COLLAPSED_SIZE : Integer.MAX_VALUE;
		int n = 0;
		for (FacetValue v : source) {
			if (out.containsKey(v.getKey()))
				continue;
			if (n++ >= limit)
				break;
			out.put(v.getKey(), v);
		}
		return new ArrayList<>(out.values());
	}

	private static boolean isBlank(String s) {
		return s == null || s.isBlank();
	}
}
