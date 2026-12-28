package io.demo.results;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneId;

/**
 * Date range options for the search results
 * (based on DateRange from the DellemuseServerApp project).
 */
public enum DateRange {

	ALL("all", "Todos"),
	LAST_3_MONTHS("3m", "Últimos 3 meses"),
	LAST_YEAR("1y", "Último año"),
	LAST_2_YEARS("2y", "Últimos 2 años"),
	LAST_5_YEARS("5y", "Últimos 5 años"),
	LAST_10_YEARS("10y","Últimos 10 años"),
	LAST_20_YEARS("20y", "Últimos 20 años");

	private String key;
	private final String label;

	DateRange(String key, String label) {
		this.label = label;
		this.key = key;
		
	}
	
	public String getKey() {
		return key;
	}

	public String getLabel() {
		return label;
	}

	/** default selection for the selector */
	public static DateRange getDefault() {
		return LAST_10_YEARS;
	}

	/** Returns the DateRange with the given ordinal, or the default if out of range. */
	public static DateRange fromOrdinal(int ordinal) {
		DateRange[] values = values();
		return (ordinal >= 0 && ordinal < values.length) ? values[ordinal] : getDefault();
	}

	/**
	 * Returns the start {@link OffsetDateTime} for this range (inclusive),
	 * or {@code null} if the range is {@link #ALL}.
	 */
	public OffsetDateTime getFrom(ZoneId zoneId) {
		LocalDate today = LocalDate.now(zoneId);
		switch (this) {
		case LAST_3_MONTHS:			return today.minusMonths(3).atStartOfDay(zoneId).toOffsetDateTime();
		case LAST_YEAR:				return today.minusYears(1).atStartOfDay(zoneId).toOffsetDateTime();
		case LAST_2_YEARS:			return today.minusYears(2).atStartOfDay(zoneId).toOffsetDateTime();
		case LAST_5_YEARS:			return today.minusYears(5).atStartOfDay(zoneId).toOffsetDateTime();
		case LAST_10_YEARS:			return today.minusYears(10).atStartOfDay(zoneId).toOffsetDateTime();
		case LAST_20_YEARS:			return today.minusYears(20).atStartOfDay(zoneId).toOffsetDateTime();
		case ALL:
		default:
			return null;
		}
	}

	/**
	 * Estimates the range from the {@code fromDate} (ISO-8601 instant) used by a
	 * query executed at {@code reference} (null -> now). Missing or invalid
	 * fromDate -> {@link #ALL}.
	 */
	public static DateRange estimate(String fromDate, OffsetDateTime reference) {
		if (fromDate == null || fromDate.isBlank())
			return ALL;
		try {
			ZoneId zone = ZoneId.systemDefault();
			LocalDate from = OffsetDateTime.parse(fromDate).atZoneSameInstant(zone).toLocalDate();
			LocalDate ref = (reference != null ? reference.atZoneSameInstant(zone) : java.time.ZonedDateTime.now(zone)).toLocalDate();
			// tolerance of a few days, the fromDate is computed at search time
			DateRange best = ALL;
			long bestDiff = Long.MAX_VALUE;
			for (DateRange r : values()) {
				if (r == ALL)
					continue;
				LocalDate expected = r.getFromDate(ref);
				long diff = Math.abs(java.time.temporal.ChronoUnit.DAYS.between(expected, from));
				if (diff < bestDiff) {
					bestDiff = diff;
					best = r;
				}
			}
			return best;
		} catch (Exception e) {
			return ALL;
		}
	}
	
	/**
	 * Estimates the range from a {@code from} date and the {@code to} date of the
	 * query (null -> current day). A null {@code from} -> {@link #ALL}.
	 */
	public static DateRange estimate(OffsetDateTime from, OffsetDateTime to) {
		if (from == null)
			return ALL;
		try {
			ZoneId zone = ZoneId.systemDefault();
			LocalDate fromDate = from.atZoneSameInstant(zone).toLocalDate();
			LocalDate ref = (to != null ? to.atZoneSameInstant(zone) : java.time.ZonedDateTime.now(zone)).toLocalDate();
			DateRange best = ALL;
			long bestDiff = Long.MAX_VALUE;
			for (DateRange r : values()) {
				if (r == ALL)
					continue;
				long diff = Math.abs(java.time.temporal.ChronoUnit.DAYS.between(r.getFromDate(ref), fromDate));
				if (diff < bestDiff) {
					bestDiff = diff;
					best = r;
				}
			}
			return best;
		} catch (Exception e) {
			return ALL;
		}
	}

	public static DateRange fromKey(String key) {
		if (key != null)
			for (DateRange r : values())
				if (r.key.equalsIgnoreCase(key))
					return r;
		return getDefault();
	}
	

	private LocalDate getFromDate(LocalDate today) {
		switch (this) {
		case LAST_3_MONTHS:	return today.minusMonths(3);
		case LAST_YEAR:		return today.minusYears(1);
		case LAST_2_YEARS:	return today.minusYears(2);
		case LAST_5_YEARS:	return today.minusYears(5);
		case LAST_10_YEARS:	return today.minusYears(10);
		case LAST_20_YEARS:	return today.minusYears(20);
		default:			return today;
		}
	}

	@Override
	public String toString() {
		return label;
	}
}
