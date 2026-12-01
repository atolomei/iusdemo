package io.demo.web.detail;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.Session;
import org.apache.wicket.model.IModel;

import io.demo.model.Query;
import io.demo.model.RAGDocumento;

/**
 * Fixed list of results displayed in the toolbar of {@link DemoFalloPage}.
 * Kept in the Wicket session, so the page URL only holds the document id.
 */
public class FalloResults implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final String KEY = "io.demo.web.detail.FalloResults";

	private final List<IModel<RAGDocumento>> items;
	private final IModel<Query> query;

	private FalloResults(List<IModel<RAGDocumento>> items, IModel<Query> query) {
		this.items = items;
		this.query = query;
	}

	public List<IModel<RAGDocumento>> getItems() {
		return items;
	}

	public IModel<Query> getQuery() {
		return query;
	}

	@SuppressWarnings("unchecked")
	public static void set(List<? extends IModel<? extends RAGDocumento>> items, IModel<Query> query) {
		Session session = Session.get();
		session.bind();
		List<IModel<RAGDocumento>> copy = new ArrayList<IModel<RAGDocumento>>();
		for (IModel<? extends RAGDocumento> m : items)
			copy.add((IModel<RAGDocumento>) m);
		session.setAttribute(KEY, new FalloResults(copy, query));
	}

	public static Optional<FalloResults> get() {
		Session session = Session.get();
		Object o = session.getAttribute(KEY);
		if (o instanceof FalloResults r && !r.items.isEmpty())
			return Optional.of(r);
		return Optional.empty();
	}
}
