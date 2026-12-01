package io.demo.web.search;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.basic.MultiLineLabel;
import org.apache.wicket.markup.html.form.ChoiceRenderer;
import org.apache.wicket.markup.html.form.DropDownChoice;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Panel;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.search.model.SearchHit;
import io.demo.search.model.SortOption;
import io.demo.search.ui.SearchContext;

/**
 * List browser: toolbar (count, sort, pager) and the hits of the current page.
 * Only the List layout is supported.
 */
public class SearchResultsListBrowser extends Panel {

	private static final long serialVersionUID = 1L;

	private static final int PAGER_WINDOW = 2;

	private final SearchContext context;

	public SearchResultsListBrowser(String id, SearchContext context) {
		super(id);
		this.context = context;
	}

	@Override
	protected void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		add(new Label("count", () -> context.getResponse().getTotal() + " resultados"));

		add(new DropDownChoice<SortOption>("sort", new IModel<SortOption>() {
			private static final long serialVersionUID = 1L;

			@Override
			public SortOption getObject() {
				String s = context.getQuery().getSort();
				for (SortOption o : context.getService().getSortOptions())
					if (o.getKey().equals(s))
						return o;
				return null;
			}

			@Override
			public void setObject(SortOption o) {
				context.setSort(o != null ? o.getKey() : null);
			}
		}, () -> context.getService().getSortOptions(), new ChoiceRenderer<SortOption>("label", "key")) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onInitialize() {
				super.onInitialize();
				add(new org.apache.wicket.ajax.form.AjaxFormComponentUpdatingBehavior("change") {
					private static final long serialVersionUID = 1L;

					@Override
					protected void onUpdate(org.apache.wicket.ajax.AjaxRequestTarget target) {
						target.add(SearchResultsListBrowser.this);
					}
				});
			}
		});

		ListView<SearchHit> hits = new ListView<SearchHit>("hits", () -> context.getResponse().getHits()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<SearchHit> item) {
				SearchHit h = item.getModelObject();
				Link<Void> link = new Link<Void>("open") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						context.select(h.getId());
					}
				};
				link.add(new Label("title", h.getTitle()));
				item.add(link);
				item.add(new Label("meta", (h.getType() != null ? h.getType() : "") + (h.getDate() != null ? "  ·  " + h.getDate() : "")));
				item.add(new MultiLineLabel("summary", h.getSummary()));
				if (h.getId().equals(context.getSelectedId()))
					item.add(AttributeModifier.append("class", "active"));
			}
		};
		add(hits);

		add(new Label("empty", "Sin resultados") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return context.getResponse().getTotal() == 0;
			}
		});

		add(newPager());
	}

	private WebMarkupContainer newPager() {

		WebMarkupContainer pager = new WebMarkupContainer("pager") {
			private static final long serialVersionUID = 1L;

			@Override
			public boolean isVisible() {
				return context.getResponse().getTotalPages() > 1;
			}
		};

		pager.add(new Link<Void>("first") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				context.goToPage(0);
			}

			@Override
			public boolean isEnabled() {
				return context.getResponse().hasPrevious();
			}
		});

		pager.add(new Link<Void>("prev") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				context.goToPage(context.getQuery().getPage() - 1);
			}

			@Override
			public boolean isEnabled() {
				return context.getResponse().hasPrevious();
			}
		});

		pager.add(new ListView<Integer>("pages", () -> pageWindow()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Integer> item) {
				int p = item.getModelObject();
				Link<Void> l = new Link<Void>("page") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick() {
						context.goToPage(p);
					}
				};
				l.add(new Label("number", Model.of(String.valueOf(p + 1))));
				item.add(l);
				if (p == context.getQuery().getPage())
					item.add(AttributeModifier.append("class", "active"));
			}
		});

		pager.add(new Link<Void>("next") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				context.goToPage(context.getQuery().getPage() + 1);
			}

			@Override
			public boolean isEnabled() {
				return context.getResponse().hasNext();
			}
		});

		pager.add(new Link<Void>("last") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				context.goToPage(Integer.MAX_VALUE);
			}

			@Override
			public boolean isEnabled() {
				return context.getResponse().hasNext();
			}
		});

		return pager;
	}

	private List<Integer> pageWindow() {
		int total = context.getResponse().getTotalPages();
		int cur = context.getQuery().getPage();
		List<Integer> l = new ArrayList<>();
		for (int i = Math.max(0, cur - PAGER_WINDOW); i <= Math.min(total - 1, cur + PAGER_WINDOW); i++)
			l.add(i);
		return l;
	}
}
