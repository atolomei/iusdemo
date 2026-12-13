package io.demo.markdown.web;

/**
 * Minimal JSON string encoder for values embedded in inline JavaScript.
 * <p>
 * Besides the JSON escapes, it escapes {@code < > & ' /} and U+2028/U+2029 so
 * the result is safe inside a {@code <script>} block and in Ajax responses
 * (no {@code </script>} breakout, no HTML comment tricks).
 */
public final class JsonStrings {

	private JsonStrings() {
	}

	/** Returns a quoted JSON string literal, or {@code null} for null. */
	public static String quote(String value) {
		if (value == null)
			return "null";
		StringBuilder sb = new StringBuilder(value.length() + 16);
		sb.append('"');
		for (int i = 0; i < value.length(); i++) {
			char c = value.charAt(i);
			switch (c) {
			case '"':
				sb.append("\\\"");
				break;
			case '\\':
				sb.append("\\\\");
				break;
			case '\n':
				sb.append("\\n");
				break;
			case '\r':
				sb.append("\\r");
				break;
			case '\t':
				sb.append("\\t");
				break;
			case '\b':
				sb.append("\\b");
				break;
			case '\f':
				sb.append("\\f");
				break;
			case '<':
			case '>':
			case '&':
			case '\'':
			case '/':
			case '\u2028':
			case '\u2029':
				unicode(sb, c);
				break;
			default:
				if (c < 0x20 || c == 0x7f)
					unicode(sb, c);
				else
					sb.append(c);
			}
		}
		sb.append('"');
		return sb.toString();
	}

	private static void unicode(StringBuilder sb, char c) {
		sb.append("\\u");
		String hex = Integer.toHexString(c);
		for (int k = hex.length(); k < 4; k++)
			sb.append('0');
		sb.append(hex);
	}
}
