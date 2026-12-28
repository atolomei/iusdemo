package io.demo.web.search;

/** Sort criteria of the search results list. */
public enum SearchOrder {

	RELEVANCE("Relevancia"), DATE_ASC("Fecha (asc)"), DATE_DESC("Fecha (desc)"), TITLE("Título");

	private final String label;

	private SearchOrder(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	public String getKey() {
		return name();
	}
}
