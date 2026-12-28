package io.demo.web.search;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;

import io.demo.model.catalog.Juez;
import io.demo.model.catalog.Materia;
import io.demo.model.catalog.TipoDocumento;
import io.demo.search.model.DateRange;
import io.demo.search.ui.SearchContext;
import io.demo.service.JudicialCatalogService;
import io.demo.service.ServiceLocator;
import wktui.base.BasePanel;

/**
 * Filters applied to the search, all removable: the ones received from the
 * search form (texto, período, materia, juez, tipo) and the ones selected in the
 * {@link FiltersPanel}.
 */
public class AppliedFiltersPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	/** characters of the query text shown while collapsed */
	private static final int TEXT_SIZE = 80;

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	/** one chip: a filter and its values (several values are an OR) */
	private static class Applied implements Serializable {
		private static final long serialVersionUID = 1L;
		final String name;
		/** null for a filter of the search form */
		final String facet;
		final List<String> texts = new ArrayList<>();
		/** key of the form filter, or facet values (same order as texts) */
		final List<String> values = new ArrayList<>();

		Applied(String name, String facet) {
			this.name = name;
			this.facet = facet;
		}

		Applied add(String text, String value) {
			texts.add(text);
			values.add(value);
			return this;
		}

		boolean isText() {
			return facet == null && values.contains("text");
		}
	}

	private final SearchContext context;
	private boolean expanded = false;

	public AppliedFiltersPanel(String id, SearchContext context) {
		super(id);
		this.context = context;
		setOutputMarkupId(true);
	}

	@Override
	public boolean isVisible() {
		return context.hasAppliedFilters();
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();

		add(new ListView<Applied>("chips", () -> appliedFilters()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Applied> item) {
				Applied a = item.getModelObject();
				item.add(new Label("filterName", a.name));

				item.add(new ListView<String>("values", a.texts) {
					private static final long serialVersionUID = 1L;

					@Override
					protected void populateItem(ListItem<String> value) {
						int index = value.getIndex();
						value.add(new WebMarkupContainer("separator").setVisible(index > 0));
						AjaxLink<Void> l = new AjaxLink<Void>("remove") {
							private static final long serialVersionUID = 1L;

							@Override
							public void onClick(AjaxRequestTarget target) {
								removeFilter(a, a.values.get(index), target);
							}
						};
						l.add(new Label("filterValue", value.getModelObject()));
						value.add(l);
					}
				});

				// expands / collapses a long query text
				AjaxLink<Void> toggle = new AjaxLink<Void>("toggleText") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						expanded = !expanded;
						target.add(AppliedFiltersPanel.this);
					}
				};
				toggle.add(new Label("toggleLabel", () -> expanded ? "colapsar" : "expandir"));
				toggle.setVisible(a.isText() && getQueryText().length() > TEXT_SIZE);
				item.add(toggle);
			}
		});

		add(new AjaxLink<Void>("clearAll") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				context.clearFilters();
				fire(new SearchListEvents.FiltersEvent(target));
			}
		});
	}

	private void removeFilter(Applied a, String value, AjaxRequestTarget target) {
		if (a.facet == null)
			context.removeFormFilter(value);
		else if (value != null)
			context.removeValue(a.facet, value);
		else
			context.clearFacet(a.facet);
		fire(new SearchListEvents.FiltersEvent(target));
	}

	/** query text, cut to {@link #TEXT_SIZE} characters unless expanded */
	private String displayedText() {
		String s = getQueryText();
		return (expanded || s.length() <= TEXT_SIZE) ? s : s.substring(0, TEXT_SIZE) + " ….";
	}

	private String getQueryText() {
		return String.valueOf(context.getFormFilters().getOrDefault("text", ""));
	}

	private List<Applied> appliedFilters() {
		List<Applied> l = new ArrayList<>();

		if (context.getFormFilters().containsKey("text"))
			l.add(new Applied("Texto", null).add(displayedText(), "text"));

		for (Map.Entry<String, Object> e : context.getFormFilters().entrySet()) {
			String key = e.getKey();
			if (key.equals("fecha"))
				l.add(new Applied("Período", null).add(period(String.valueOf(e.getValue())), key));
			else if (key.equals(Materia.ClassifierAlias))
				l.add(new Applied("Materia", null).add(names(e.getValue(), true), key));
			else if (key.equals(Juez.ClassifierAlias))
				l.add(new Applied("Juez", null).add(names(e.getValue(), false), key));
			else if (key.equals(TipoDocumento.ClassifierAlias) && e.getValue() instanceof List<?> ids && ids.size() == 1)
				l.add(new Applied("Tipo", null).add(catalog().findTipoDocumento(String.valueOf(ids.get(0))).getLabel(), key));
		}

		for (Map.Entry<String, List<String>> e : context.getQuery().getFilters().entrySet()) {
			Applied a = new Applied(context.getLabel(e.getKey()), e.getKey());
			for (String v : e.getValue())
				a.add(context.getLabel(v), v);
			l.add(a);
		}

		for (Map.Entry<String, DateRange> e : context.getQuery().getDateRanges().entrySet()) {
			DateRange r = e.getValue();
			String range = (r.getFrom() != null ? r.getFrom().format(DATE) : "...") + " - " + (r.getTo() != null ? r.getTo().format(DATE) : "...");
			l.add(new Applied("Período", e.getKey()).add(range, null));
		}
		return l;
	}

	/** "2016-12-24 TO *" -> "24/12/2016 - ..." */
	private static String period(String value) {
		List<String> parts = new ArrayList<>();
		for (String p : value.split(" TO "))
			parts.add(p.equals("*") ? "..." : LocalDate.parse(p).format(DATE));
		return String.join(" - ", parts);
	}

	private static JudicialCatalogService catalog() {
		return (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
	}

	/** names of the materias or judges with the given ids */
	private String names(Object ids, boolean materia) {
		JudicialCatalogService catalog = catalog();
		List<String> names = new ArrayList<>();
		for (Object o : (Collection<?>) ids) {
			String id = String.valueOf(o);
			String name = id;
			if (materia) {
				for (Materia m : catalog.getMaterias())
					if (m.getId().equals(id))
						name = m.getLabel();
			} else {
				Juez j = catalog.findJuez(id);
				if (!j.isTodos())
					name = j.getApellidoNombre();
			}
			names.add(name);
		}
		return String.join(", ", names);
	}
}
