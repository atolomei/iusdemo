package io.demo.search.model;

import java.io.Serializable;
import java.time.LocalDate;

import lombok.Data;

/** One result of a search, as shown in the list browser. */
@Data
public class SearchHit implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;
	private String title;
	private String summary;
	private String type;
	private LocalDate date;
}
