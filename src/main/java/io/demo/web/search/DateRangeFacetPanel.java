package io.demo.web.search;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;

import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.ajax.markup.html.form.AjaxButton;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.form.Form;
import org.apache.wicket.markup.html.form.TextField;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;

import io.demo.search.model.DateRange;
import io.demo.search.model.Facet;
import io.demo.search.ui.SearchContext;
import wktui.base.BasePanel;
import wktui.base.ModelPanel;

/**
 * Date facet: multiple selection of years plus a From - To selector with day, month and
 * year precision. Years and the From-To range are mutually exclusive (the last
 * one applied wins).
 */
public class DateRangeFacetPanel extends ModelPanel<Facet> {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;
	private final String facetName;

	private String from;
	private String to;
	/** no limit here: the server limits the years, and also sends relative ranges */
	private static final int SIZE = Integer.MAX_VALUE;

	private final FacetValuesPanel years;
	/** true while the From - To editor is open */
	private boolean editing = false;

	public DateRangeFacetPanel(String id, IModel<Facet> model, SearchContext context) {
		super(id, model);
		this.context = context;
		this.facetName = model.getObject().getName();
		this.years = new FacetValuesPanel("years", model, context, SIZE, true);
	}

	/** hidden without items, unless a date range is applied */
	@Override
	public boolean isVisible() {
		return years.hasItems() || context.getQuery().getDateRanges().containsKey(facetName);
	}

	private Facet getFacet() {
		return getModel().getObject();
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		DateRange current = context.getQuery().getDateRanges().get(facetName);
		if (current != null) {
			from = current.getFrom() != null ? current.getFrom().toString() : null;
			to = current.getTo() != null ? current.getTo().toString() : null;
		}

		add(new Label("label", () -> getFacet().getLabel()));

		add(new AjaxLink<Void>("clear") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				from = null;
				to = null;
				context.clearFacet(facetName);
				fire(new SearchListEvents.FiltersEvent(target));
			}

			@Override
			public boolean isVisible() {
				return !context.getQuery().getValues(facetName).isEmpty() || context.getQuery().getDateRanges().containsKey(facetName);
			}
		});

		add(years);

		add(new AjaxLink<Void>("selectRange") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editing = true;
				target.add(DateRangeFacetPanel.this);
			}

			@Override
			public boolean isVisible() {
				return !editing;
			}
		});

		WebMarkupContainer editor = new WebMarkupContainer("editor") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return editing;
			}
		};
		add(editor);

		Form<Void> form = new Form<Void>("form");
		editor.add(form);
		form.add(new DateInput("from", field(true)));
		form.add(new DateInput("to", field(false)));

		editor.add(new org.apache.wicket.markup.html.panel.FeedbackPanel("feedback", new org.apache.wicket.feedback.ContainerFeedbackMessageFilter(this)));

		form.add(new AjaxLink<Void>("cancel") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick(AjaxRequestTarget target) {
				editing = false;
				form.clearInput();
				target.add(DateRangeFacetPanel.this);
			}
		});

		form.add(new AjaxButton("apply", form) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onSubmit(AjaxRequestTarget target) {
				apply(target);
			}

			@Override
			protected void onError(AjaxRequestTarget target) {
				target.add(DateRangeFacetPanel.this);
			}
		});
	}

	/** applies the From - To range and runs the search again */
	private void apply(AjaxRequestTarget target) {
		try {
			LocalDate f = parse(from);
			LocalDate t = parse(to);
			if (f != null && t != null && f.isAfter(t)) {
				error("La fecha 'Desde' debe ser anterior a 'Hasta'");
				target.add(this);
				return;
			}
			editing = false;
			context.setDateRange(facetName, f, t);
			fire(new SearchListEvents.FiltersEvent(target));
		} catch (DateTimeParseException e) {
			error("Fecha invalida");
			target.add(this);
		}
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
