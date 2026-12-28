package io.demo.search.lexical;

import java.util.ArrayList;
import java.util.List;

import io.demo.search.model.SearchResponse;
import lombok.Getter;
import lombok.Setter;

/** One mapped page of a lexical search. */
@Getter
@Setter
public class LexicalSearchResponse extends SearchResponse {

	private static final long serialVersionUID = 1L;

	private List<LexicalDocumento> documents = new ArrayList<>();

	/** true if the server could not be reached or returned an error */
	private boolean error = false;
}
