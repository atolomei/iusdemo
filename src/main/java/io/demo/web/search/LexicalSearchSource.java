package io.demo.web.search;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.model.RAGDocumento;
import io.demo.search.ui.SearchContext;
import io.wktui.struct.list.PagedDataSource;

/**
 * Results of a lexical search. The current page is cached by the
 * {@link SearchContext}, the server is called only when the criteria or the page
 * change.
 */
public class LexicalSearchSource implements PagedDataSource<RAGDocumento> {

	private static final long serialVersionUID = 1L;

	private final SearchContext context;
	private final SearchListState state;

	public LexicalSearchSource(SearchContext context, SearchListState state) {
		this.context = context;
		this.state = state;
	}

	@Override
	public long size() {
		return context.getLexicalResponse().getTotal();
	}

	@Override
	public List<RAGDocumento> fetch(long offset, long limit) {
		int pageSize = state.getPageSize().intValue();
		context.prepareLexical((int) (offset / pageSize), pageSize, toSort(state.getOrder()));
		return new ArrayList<RAGDocumento>(context.getLexicalResponse().getDocuments());
	}

	@Override
	public IModel<RAGDocumento> model(RAGDocumento item) {
		return Model.of(item);
	}

	/** sort value of the server. By date it only sorts in descending order. */
	static String toSort(SearchOrder order) {
		if (order == SearchOrder.TITLE)
			return "title";
		if (order == SearchOrder.DATE_DESC)
			return "fecha";
		return "relevance";
	}
}
