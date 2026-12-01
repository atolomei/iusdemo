package io.demo.web.search;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.Model;

import io.demo.search.model.DateRange;
import io.demo.search.model.Facet;
import io.demo.search.model.FacetType;
import io.demo.search.ui.SearchContext;

/** Applied filters (removable) and the facets returned by the server for the current result set. */
public class FiltersPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private static class Applied implements Serializable {
		private static final long serialVersionUID = 1L;
		String facet;
		String value; // null for a date range
		String text;
	}

	private final SearchContext context;

	public FiltersPanel(String id, SearchContext context) {
		super(id);
		this.context = context;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		WebMarkupContainer applied = new WebMarkupContainer("applied") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return context.getQuery().hasFilters();
			}
		};

		applied.add(new Link<Void>("clearAll") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				context.clearFilters();
			}
		});

		applied.add(new ListView<Applied>("chips", () -> appliedFilters()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Applied> item) {
				Applied a = item.getModelObject();
				Link<Void> l = new Link<Void>("remove") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						if (a.value != null)
							context.removeValue(a.facet, a.value);
						else
							context.clearFacet(a.facet);
					}
				};
				l.add(new Label("text", a.text));
				item.add(l);
			}
		});
		add(applied);

		add(new ListView<Facet>("facets", () -> context.getResponse().getFacets()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Facet> item) {
				Facet f = item.getModelObject();
				if (f.getType() == FacetType.DATE_RANGE)
					item.add(new DateRangeFacetPanel("facet", Model.of(f), context));
				else
					item.add(new ListFacetPanel("facet", Model.of(f), context));
			}
		});
	}

	private List<Applied> appliedFilters() {
		List<Applied> l = new ArrayList<>();
		for (Map.Entry<String, List<String>> e : context.getQuery().getFilters().entrySet()) {
			for (String v : e.getValue()) {
				Applied a = new Applied();
				a.facet = e.getKey();
				a.value = v;
				a.text = e.getKey() + ": " + v;
				l.add(a);
			}
		}
		for (Map.Entry<String, DateRange> e : context.getQuery().getDateRanges().entrySet()) {
			DateRange r = e.getValue();
			Applied a = new Applied();
			a.facet = e.getKey();
			a.text = e.getKey() + ": " + (r.getFrom() != null ? r.getFrom() : "...") + " - " + (r.getTo() != null ? r.getTo() : "...");
			l.add(a);
		}
		return l;
	}
}
