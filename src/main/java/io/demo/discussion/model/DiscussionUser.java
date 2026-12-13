package io.demo.discussion.model;

import java.io.Serializable;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Minimal user representation. No credentials.
 * <p>
 * {@code kbeeid} is the identifier the application uses to refer to the user
 * (the PostgreSQL implementation uses {@code users.id} as a string, which is
 * stable and does not change when the user is later linked to KBEE).
 * {@code localId} is the id of the local user and {@code kbeeUserId} the id in
 * the KBEE Server, null until the user is mapped.
 * </p>
 */
@Getter
@Setter
@NoArgsConstructor
public class DiscussionUser implements Serializable {
	private static final long serialVersionUID = 1L;

	
	
	private String kbeeid;
	private String displayName;
	/** id of the local application user (users.id); null if not applicable */
	private Long localId;
	/** id of the user in the KBEE Server; null until mapped */
	private String kbeeUserId;
	/** "Lastname, Firstname" (null if unknown); used to sort lists of users */
	private String sortName;
	private String firstName;
	private String lastName;

	/** "Lastname, Firstname"; falls back to the sort name or the display name if unknown */
	public String getLastFirstName() {
		String last = lastName == null ? "" : lastName.trim();
		String first = firstName == null ? "" : firstName.trim();
		if (!last.isEmpty() && !first.isEmpty())
			return last + ", " + first;
		if (!last.isEmpty())
			return last;
		if (!first.isEmpty())
			return first;
		if (sortName != null && !sortName.isBlank())
			return sortName;
		return displayName != null ? displayName : "";
	}

	/** sorts by lastname, firstname (accent and case insensitive) */
	public static final java.util.Comparator<DiscussionUser> BY_NAME = new ByName();

	private static final class ByName implements java.util.Comparator<DiscussionUser>, Serializable {
		private static final long serialVersionUID = 1L;
		private static final java.text.Collator COLLATOR = newCollator();

		private static java.text.Collator newCollator() {
			java.text.Collator c = java.text.Collator.getInstance(java.util.Locale.forLanguageTag("es"));
			c.setStrength(java.text.Collator.PRIMARY);
			return c;
		}

		private static String key(DiscussionUser u) {
			if (u.sortName != null)
				return u.sortName;
			return u.displayName != null ? u.displayName : "";
		}

		@Override
		public int compare(DiscussionUser a, DiscussionUser b) {
			return COLLATOR.compare(key(a), key(b));
		}
	}

	public DiscussionUser(String kbeeid, String displayName) {
		this.kbeeid = kbeeid;
		this.displayName = displayName;
	}

	public DiscussionUser(String kbeeid, String displayName, Long localId, String kbeeUserId) {
		this.kbeeid = kbeeid;
		this.displayName = displayName;
		this.localId = localId;
		this.kbeeUserId = kbeeUserId;
	}

	public DiscussionUser copy() {
		DiscussionUser u = new DiscussionUser(kbeeid, displayName, localId, kbeeUserId);
		u.sortName = sortName;
		u.firstName = firstName;
		u.lastName = lastName;
		return u;
	}
}