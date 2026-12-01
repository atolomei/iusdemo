package io.demo.web.search;

import java.util.Optional;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.Model;
import org.apache.wicket.request.mapper.parameter.PageParameters;
import org.wicketstuff.annotation.mount.MountPath;

import io.demo.model.User;
import io.demo.search.ui.SearchContext;
import io.demo.web.page.BasePage;

/**
 * Search page: initial query form, list browser with the results returned by the
 * server (paginated) and a filters panel with the facets of the result set.
 * <p>
 * It only talks to the DM layer through {@link SearchContext}.
 * </p>
 */
@MountPath("/search")
public class SearchPage extends BasePage {

	private static final long serialVersionUID = 1L;

	private final SearchContext context = new SearchContext();

	public SearchPage(PageParameters parameters) {
		super(parameters);
		if (!parameters.get("q").isEmpty())
			context.newSearch(parameters.get("q").toString());
	}

	@Override
	public boolean canAccess(Optional<User> user) {
		return user.isPresent();
	}

	@Override
	protected void addListeners() {
	}

	@Override
	protected String getToolbarTitle() {
		return "Busqueda";
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new Label("pageName", Model.of("Busqueda")));
		add(new SearchFormPanel("searchForm", context));
		add(new FiltersPanel("filters", context));
		add(new DocumentDetailPanel("detail", context));
		add(new SearchResultsListBrowser("results", context));
	}
}
