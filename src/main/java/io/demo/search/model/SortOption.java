package io.demo.search.model;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SortOption implements Serializable {

	private static final long serialVersionUID = 1L;

	private String key;
	private String label;
}
