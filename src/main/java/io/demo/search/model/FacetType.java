package io.demo.search.model;

public enum FacetType {
	/** multi value list (with value search for large lists) */
	LIST,
	/** year multi select plus From-To (day, month, year) */
	DATE_RANGE,
	/** thesaurus: starts as a list selector, detailed form to be defined */
	THESAURUS
}
