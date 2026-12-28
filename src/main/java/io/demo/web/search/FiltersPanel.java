package io.demo.web.search;

import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.Model;

import io.demo.search.model.Facet;
import io.demo.search.model.FacetType;
import io.demo.search.ui.SearchContext;
import wktui.base.BasePanel;

/** {@link AppliedFiltersPanel} and the facets returned by the server for the current result set. */
public class FiltersPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;

	public FiltersPanel(String id, SearchContext context) {
		super(id);
		this.context = context;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		add(new AppliedFiltersPanel("applied", context));

		add(new ListView<Facet>("facets", () -> context.getResponse().getFacets()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Facet> item) {
				Facet f = item.getModelObject();
				if (f.getType() == FacetType.DATE_RANGE)
					item.add(new DateRangeFacetPanel("facet", Model.of(f), context));
				else {
					// reloaded by name, so the panel can be refreshed by itself
					String name = f.getName();
					item.add(new ListFacetPanel("facet", () -> context.getFacet(name), context));
				}
			}
		});
	}
}
