package io.demo.web.search;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxCheckBox;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.PropertyModel;

import io.demo.search.model.Facet;
import io.demo.search.model.FacetValue;
import io.demo.search.ui.SearchContext;
import wktui.base.BasePanel;

/**
 * Values of a facet with multiple selection: the user checks several values and
 * applies them together (OR). Only the first values are displayed, "ver más"
 * shows the next ones. Refreshed through ajax, so the checks are kept.
 */
public class FacetValuesPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;
	private final IModel<Facet> facet;
	/** number of values added by each "ver más" */
	private final int size;
	/** true -> values ordered by label, descending (years) */
	private final boolean newestFirst;

	private final Set<String> checked = new java.util.LinkedHashSet<>();
	/** values obtained from the server with "ver más" */
	private final List<FacetValue> loaded = new ArrayList<>();
	private int limit;
	private String filterText;

	public FacetValuesPanel(String id, IModel<Facet> facet, SearchContext context, int size, boolean newestFirst) {
		super(id);
		this.facet = facet;
		this.context = context;
		this.size = size;
		this.limit = size;
		this.newestFirst = newestFirst;
		setOutputMarkupId(true);
	}

	/** true if there is something to display */
	public boolean hasItems() {
		return !facet.getObject().getValues().isEmpty() || !applied().isEmpty();
	}

	private List<String> applied() {
		return context.getSelected(facet.getObject());
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		checked.addAll(applied());

		WebMarkupContainer list = new WebMarkupContainer("list");
		list.setOutputMarkupId(true);
		add(list);

		WebMarkupContainer applyContainer = new WebMarkupContainer("applyContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return !checked.equals(new HashSet<>(applied()));
			}
		};
		applyContainer.setOutputMarkupPlaceholderTag(true);
		add(applyContainer);

		applyContainer.add(new AjaxLink<Void>("apply") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				context.applySelection(facet.getObject(), checked);
				fire(new SearchListEvents.FiltersEvent(target));
			}
		});

		
		/**
		TextField<String> search = new TextField<String>("search", new PropertyModel<String>(this, "filterText")) {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return all().size() > size;
			}
		};
		search.add(new AjaxFormComponentUpdatingBehavior("input") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onUpdate(AjaxRequestTarget target) {
				target.add(list); // the input keeps the focus
			}
		});
		add(search);
		**/
		
		
		list.add(new ListView<FacetValue>("values", () -> displayed()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<FacetValue> item) {
				FacetValue v = item.getModelObject();
				String key = v.getKey();
				item.add(new AjaxCheckBox("check", new IModel<Boolean>() {
					private static final long serialVersionUID = 1L;

					@Override
					public Boolean getObject() {
						return checked.contains(key);
					}

					@Override
					public void setObject(Boolean b) {
						if (Boolean.TRUE.equals(b))
							checked.add(key);
						else
							checked.remove(key);
					}
				}) {
					private static final long serialVersionUID = 1L;

					@Override
					protected void onUpdate(AjaxRequestTarget target) {
						target.add(applyContainer);
					}
				});
				item.add(new Label("name", v.getLabel()));
				item.add(new Label("count", v.getCount() > 0 ? String.valueOf(v.getCount()) : ""));
			}
		});

		/**
		list.add(new AjaxLink<Void>("more") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				limit += size;
				int available = all().size();
				if (limit > available)
					loaded.addAll(context.loadFacetValues(facet.getObject().getName(), available, limit - available));
				target.add(FacetValuesPanel.this);
			}

			@Override
			public boolean isVisible() {
				return matching().size() > limit;
			}
		});
		**/
		
	}

	/** received and loaded values, plus the applied ones missing from them */
	private List<FacetValue> all() {
		Map<String, FacetValue> map = new LinkedHashMap<>();
		facet.getObject().getValues().forEach(v -> map.put(v.getKey(), v));
		loaded.forEach(v -> map.putIfAbsent(v.getKey(), v));
		for (String key : applied())
			map.putIfAbsent(key, new FacetValue(key, context.getLabel(key), 0));
		// checked but not applied yet, and filtered out by the server
		for (String key : checked)
			map.putIfAbsent(key, new FacetValue(key, context.getLabel(key), 0));
		List<FacetValue> list = new ArrayList<>(map.values());
		if (newestFirst)
			list.sort(Comparator.comparing(FacetValue::getLabel).reversed());
		return list;
	}

	private List<FacetValue> matching() {
		List<FacetValue> list = all();
		if (filterText != null && !filterText.isBlank()) {
			String t = filterText.trim().toLowerCase(Locale.ROOT);
			list.removeIf(v -> !v.getLabel().toLowerCase(Locale.ROOT).contains(t));
		}
		return list;
	}

	/** applied values first; applied and checked values do not count for the limit */
	private List<FacetValue> displayed() {
		List<String> applied = applied();
		List<FacetValue> list = matching();
		list.sort(Comparator.comparing(v -> !applied.contains(v.getKey())));
		List<FacetValue> out = new ArrayList<>();
		int others = 0;
		for (FacetValue v : list)
			if (applied.contains(v.getKey()) || checked.contains(v.getKey()) || others++ < limit)
				out.add(v);
		return out;
	}

	@Override
	protected void onDetach() {
		super.onDetach();
		facet.detach();
	}
}
