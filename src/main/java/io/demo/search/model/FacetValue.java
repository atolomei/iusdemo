package io.demo.search.model;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FacetValue implements Serializable {

	private static final long serialVersionUID = 1L;

	/** value sent back in {@link SearchQuery#getFilters()} */
	private String key;
	private String label;
	private long count;
}
