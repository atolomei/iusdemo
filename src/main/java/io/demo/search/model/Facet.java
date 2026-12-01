package io.demo.search.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Data;

/**
 * A filter offered by the server for the current result set. For
 * {@link FacetType#DATE_RANGE} the values are year buckets.
 */
@Data
public class Facet implements Serializable {

	private static final long serialVersionUID = 1L;

	private String name;
	private String label;
	private FacetType type = FacetType.LIST;
	private List<FacetValue> values = new ArrayList<>();

	/** true if the server has more values than the ones in {@link #values} */
	private boolean largeList;
}
