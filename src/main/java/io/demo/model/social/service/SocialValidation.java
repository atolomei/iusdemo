package io.demo.model.social.service;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

/** Validation of the external (KBEE) identifiers received by the social services. */
public final class SocialValidation {

	/** provisional limit, equal to the column length */
	public static final int MAX_ID_LENGTH = 255;

	private SocialValidation() {
	}

	/** Returns the id unchanged (case preserved) or throws if null, blank or too long. */
	public static String id(String name, String value) {
		if (value == null || value.isBlank())
			throw new IllegalArgumentException(name + " must not be null or empty");
		if (value.length() > MAX_ID_LENGTH)
			throw new IllegalArgumentException(name + " exceeds " + MAX_ID_LENGTH + " characters");
		return value;
	}

	/** Validates and deduplicates preserving the first-occurrence order. */
	public static Set<String> ids(String name, Collection<String> values) {
		if (values == null)
			throw new IllegalArgumentException(name + " must not be null");
		Set<String> set = new LinkedHashSet<>();
		for (String v : values)
			set.add(id(name, v));
		return set;
	}
}
