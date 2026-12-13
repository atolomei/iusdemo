package io.demo.markdown.web;

import java.util.regex.Pattern;

/**
 * {@code kbee-content:<id>} references inside Markdown.
 * <p>
 * The id is opaque (never converted to a number). Its charset needs no escaping
 * inside a Markdown link destination. Must stay in sync with
 * {@code CONTENT_ID_PATTERN} in {@code security.js}.
 */
public final class KbeeContentReference {

	public static final String SCHEME = "kbee-content:";

	public static final Pattern ID_PATTERN = Pattern.compile("^[A-Za-z0-9][A-Za-z0-9._~:-]{0,199}$");

	private KbeeContentReference() {
	}

	public static boolean isValidId(String id) {
		return id != null && ID_PATTERN.matcher(id).matches();
	}

	/** Escapes text to be used as Markdown link text. */
	public static String escapeLinkText(String text) {
		if (text == null)
			return "";
		String oneLine = text.replaceAll("[\\r\\n]+", " ");
		StringBuilder sb = new StringBuilder(oneLine.length() + 8);
		for (int i = 0; i < oneLine.length(); i++) {
			char c = oneLine.charAt(i);
			if (c == '\\' || c == '[' || c == ']')
				sb.append('\\');
			sb.append(c);
		}
		return sb.toString();
	}

	/**
	 * Builds {@code [title](kbee-content:id)}.
	 *
	 * @throws IllegalArgumentException if the id is invalid
	 */
	public static String toMarkdown(String id, String title) {
		if (!isValidId(id))
			throw new IllegalArgumentException("Invalid content id");
		String text = (title == null || title.isBlank()) ? id : title.trim();
		return "[" + escapeLinkText(text) + "](" + SCHEME + id + ")";
	}
}
