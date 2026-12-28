package io.demo.search.lexical;

import java.util.ArrayList;
import java.util.List;

import io.demo.model.RAGDocumento;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Light view of a lexical search hit, safe to keep in the session. The complete
 * text of the document is not included.
 */
@Getter
@Setter
@NoArgsConstructor
public class LexicalDocumento extends RAGDocumento {

	private static final long serialVersionUID = 1L;

	/** html, may be null */
	private String resumen;

	/** fragments of the text that match the search (safe html), may be empty */
	private List<String> snippets = new ArrayList<>();

	/** hrefs of the related sumarios, e.g. "file/pjsf/pjsf/51869-1" */
	private List<String> sumarioHrefs = new ArrayList<>();
}
