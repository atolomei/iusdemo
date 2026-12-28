package io.demo.model;

import java.time.OffsetDateTime;
import java.util.Locale;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "users")
@Getter
@Setter
@NoArgsConstructor
public class User extends DemoDBObject {

	public static String normalizeEmail(String e) {
		if (e == null)
			return null;
		return e.toLowerCase().trim();
	}

	public static String normalizePhone(String phone) {
		if (phone == null)
			return null;
		return phone.replaceAll("[^0-9+]", "");
	}

	@JsonProperty("firstName")
	@Column(name = "firstName")
	private String firstName;

	@JsonProperty("lasttName")
	@Column(name = "lastName")
	private String lasttName;

	@JsonProperty("puesto")
	@Column(name = "puesto")
	private String puesto;
	
	
	@JsonProperty("email")
	@Column(name = "email")
	private String email;

	@JsonProperty("phone")
	@Column(name = "phone")
	private String phone;

	@JsonProperty("zoneId")
	@Column(name = "zoneId")
	private String zoneId;

	@JsonProperty("locale")
	@Column(name = "locale")
	private String locale;
	
	@JsonProperty("password")
	@Column(name = "password")
	private String password;

	@JsonProperty("showWelcome")
	@Column(name = "showWelcome")
	private boolean showWelcome;

	@JsonProperty("initialsignindone")
	@Column(name = "initialsignindone")
	private boolean initialsignindone;

	@JsonProperty("welcomeEmailSent")
	@Column(name = "welcomeEmailSent")
	private OffsetDateTime welcomeEmailSent;

	
	@JsonProperty("role")
	@Column(name = "role")
	@Enumerated(EnumType.ORDINAL)
	private Role role;


	@JsonProperty("internal")
	@Column(name = "internal")
	private boolean internal;


	// responseNotifications: if true, the user receives email notifications when someone responds 
	// to their posts or comments. This is a user preference stored in the local database.

	@JsonProperty("responseNotifications")
	@Column(name = "responseNotifications")
	private boolean responseNotifications;

	
	/*
	 * Hooks for the future mapping to KBEE Server users (nullable: local users).
	 * Filled by a sync job. Local references always use users.id, never kbeeId.
	 * 
	 */

	/** id of the user in the KBEE Server; null while the user is local only */
	@JsonProperty("kbeeId")
	@Column(name = "kbeeid", length = 255)
	private String kbeeId;

	/** LOCAL | KBEE (origin of the master data of this user) */
	@JsonProperty("kbeeSource")
	@Column(name = "kbeesource", length = 16)
	private String kbeeSource;

	@JsonProperty("kbeeSyncedAt")
	@Column(name = "kbeesyncedat")
	private OffsetDateTime kbeeSyncedAt;

	/** snapshot of the KBEE roles (comma separated), refreshed by the sync job */
	@JsonProperty("kbeeRoles")
	@Column(name = "kbeeroles", length = 1024)
	private String kbeeRoles;

	public Locale getLocale() {
		if (this.locale==null)
			return null;
		return Locale.forLanguageTag(this.locale);
	}

	public String getFirstName() {
		return firstName;
	}

	public String getLastName() {
		return lasttName;
	}

	public String getEmail() {
		return email;
	}

	/** Username is stored in the base {@code name} field. */
	public String getUsername() {
		return getName();
	}

	public String getPassword() {
		return password;
	}

	public void setPassword(String password) {
		this.password = password;
	}

	public String getPhone() {
		return phone;
	}

	public void setPhone(String phone) {
		this.phone = phone;
	}

	public Role getRole() {
		return role;
	}

	public void setRole(Role role) {
		this.role = role;
	}

	/** Spring Security authority for this user (single role model). */
	public java.util.List<String> getRolesAsString() {
		// every authenticated user has ROLE_USER; admins also get ROLE_ADMIN,
		// sysadmins get ROLE_SYSADMIN and ROLE_ADMIN
		java.util.List<String> roles = new java.util.ArrayList<String>();
		roles.add(Role.ROLE_USER);
		if (role == Role.ADMIN || role == Role.SYSADMIN)
			roles.add(Role.ROLE_ADMIN);
		if (role == Role.SYSADMIN)
			roles.add(Role.ROLE_SYSADMIN);
		return roles;
	}

	/**
	 * Display name: "first last", falling back to the email if no name is set.
	 */
	public String getDisplayname() {
		StringBuilder sb = new StringBuilder();
		if (firstName != null)
			sb.append(firstName);
		if (lasttName != null) {
			if (sb.length() > 0)
				sb.append(" ");
			sb.append(lasttName);
		}
		if (sb.length() == 0 && getName() != null)
			sb.append(getName());
		return sb.toString();
	}
	

 
	public static String getIcon() {
		return Icons.User;
	}

	

}
