package io.demo.web.search;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.search.model.DateRange;
import io.demo.search.model.Facet;
import io.demo.search.model.FacetValue;
import io.demo.search.ui.SearchContext;

/**
 * Date facet: multi select by year plus a From - To selector with day, month and
 * year precision. Years and the From-To range are mutually exclusive (the last
 * one applied wins).
 */
public class DateRangeFacetPanel extends Panel {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;
	private final String facetName;

	private String from;
	private String to;

	public DateRangeFacetPanel(String id, IModel<Facet> model, SearchContext context) {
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

		DateRange current = context.getQuery().getDateRanges().get(facetName);
		if (current != null) {
			from = current.getFrom() != null ? current.getFrom().toString() : null;
			to = current.getTo() != null ? current.getTo().toString() : null;
		}

		add(new Label("label", () -> getFacet().getLabel()));

		add(new Link<Void>("clear") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				from = null;
				to = null;
				context.clearFacet(facetName);
			}

			@Override
			public boolean isVisible() {
				return !context.getQuery().getValues(facetName).isEmpty() || context.getQuery().getDateRanges().containsKey(facetName);
			}
		});

		add(new ListView<FacetValue>("years", () -> getFacet().getValues()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<FacetValue> item) {
				FacetValue v = item.getModelObject();
				boolean sel = context.isSelected(facetName, v.getKey());
				Link<Void> l = new Link<Void>("toggle") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						from = null;
						to = null;
						context.toggleValue(facetName, v.getKey());
					}
				};
				l.add(new Label("check", sel ? "☑" : "☐"));
				l.add(new Label("name", v.getLabel()));
				item.add(l);
				item.add(new Label("count", String.valueOf(v.getCount())));
				if (sel)
					item.add(AttributeModifier.append("class", "fw-bold"));
			}
		});

		Form<Void> form = new Form<Void>("form") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit() {
				try {
					LocalDate f = parse(from);
					LocalDate t = parse(to);
					if (f != null && t != null && f.isAfter(t)) {
						error("La fecha 'Desde' debe ser anterior a 'Hasta'");
						return;
					}
					context.setDateRange(facetName, f, t);
				} catch (DateTimeParseException e) {
					error("Fecha invalida");
				}
			}
		};
		form.add(new DateInput("from", field(true)));
		form.add(new DateInput("to", field(false)));
		add(form);
		add(new org.apache.wicket.markup.html.panel.FeedbackPanel("feedback", new org.apache.wicket.feedback.ContainerFeedbackMessageFilter(this)));
	}

	/** Text field that can be bound to an {@code <input type="date">}. Value is an ISO yyyy-MM-dd string. */
	private static class DateInput extends TextField<String> {
		private static final long serialVersionUID = 1L;

		DateInput(String id, IModel<String> model) {
			super(id, model, String.class);
		}

		@Override
		protected String[] getInputTypes() {
			return new String[] { "text", "date" };
		}
	}

	private IModel<String> field(boolean isFrom) {
		return new IModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			public String getObject() {
				return isFrom ? from : to;
			}

			@Override
			public void setObject(String o) {
				if (isFrom)
					from = o;
				else
					to = o;
			}
		};
	}

	private static LocalDate parse(String s) {
		return (s == null || s.isBlank()) ? null : LocalDate.parse(s.trim());
	}
}
