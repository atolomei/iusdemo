package io.demo.search.model;

import java.io.Serializable;
import java.time.LocalDate;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Inclusive date range. Either end may be null (open range).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DateRange implements Serializable {

	private static final long serialVersionUID = 1L;

	private LocalDate from;
	private LocalDate to;

	public boolean isEmpty() {
		return from == null && to == null;
	}

	public boolean contains(LocalDate d) {
		if (d == null)
			return false;
		if (from != null && d.isBefore(from))
			return false;
		if (to != null && d.isAfter(to))
			return false;
		return true;
	}
}
