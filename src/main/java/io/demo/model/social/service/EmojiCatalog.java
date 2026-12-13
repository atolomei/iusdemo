package io.demo.model.social.service;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Catalog of allowed emojis. Each entry is a Unicode string (it may be a
 * sequence of code points). The entry is the canonical form; the same emoji
 * without the variation selector U+FE0F is accepted and mapped to the
 * canonical form. Sequences are never split or otherwise altered.
 * <p>
 * Configurable with the property {@code ateneo.social.allowed-emojis}
 * (comma separated). The final catalog is defined by the UI.
 * </p>
 */
@Component
public class EmojiCatalog {

	private static final String VS16 = "\uFE0F";

	public static final List<String> DEFAULTS = List.of("\uD83D\uDC4D", "\uD83D\uDC4F", "\uD83D\uDCA1", "\uD83E\uDD14", "\u2764\uFE0F");

	private final Map<String, String> canonical = new LinkedHashMap<>();

	@Autowired
	public EmojiCatalog(@Value("${ateneo.social.allowed-emojis:}") String csv) {
		this(csv == null || csv.isBlank() ? DEFAULTS : Arrays.stream(csv.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList());
	}

	public EmojiCatalog(List<String> allowed) {
		for (String e : allowed) {
			canonical.put(e, e);
			String bare = e.replace(VS16, "");
			if (!bare.isEmpty())
				canonical.putIfAbsent(bare, e);
		}
	}

	/** @throws IllegalArgumentException if null, empty or not in the catalog */
	public String canonicalize(String emoji) {
		if (emoji == null || emoji.isEmpty())
			throw new IllegalArgumentException("emoji must not be null or empty");
		String c = canonical.get(emoji);
		if (c == null)
			throw new IllegalArgumentException("emoji not allowed -> " + emoji);
		return c;
	}

	public boolean isAllowed(String emoji) {
		return emoji != null && canonical.containsKey(emoji);
	}
}
