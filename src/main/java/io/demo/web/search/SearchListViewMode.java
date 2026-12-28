package io.demo.web.search;

/** How every item of the results list is displayed. */
public enum SearchListViewMode {

	TITLE("Título"), EXPANDED("Expandido");

	private final String label;

	private SearchListViewMode(String label) {
		this.label = label;
	}

	public String getLabel() {
		return label;
	}

	public String getKey() {
		return name();
	}
}
