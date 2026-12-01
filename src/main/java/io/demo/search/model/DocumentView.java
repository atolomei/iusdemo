package io.demo.search.model;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import lombok.Data;

/** Document detail, as shown in the detail panel. */
@Data
public class DocumentView implements Serializable {

	private static final long serialVersionUID = 1L;

	private String id;
	private String title;
	private String body;
	private LocalDate date;
	private Map<String, String> properties = new LinkedHashMap<>();
}
