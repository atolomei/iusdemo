package io.demo.model;

import java.util.HashMap;
import java.util.Map;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Last selections made by a user (search form and others), one row per user.
 * The keys are the ones defined in {@link UserPreferences}.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "userselections")
@Getter
@Setter
@NoArgsConstructor
public class UserSelections extends DemoDBObject {

	@ManyToOne(fetch = FetchType.LAZY, cascade = jakarta.persistence.CascadeType.DETACH, targetEntity = User.class)
	@Fetch(FetchMode.SELECT)
	@JoinColumn(name = "user_id", nullable = false)
	@JsonManagedReference
	@JsonBackReference
	@JsonProperty("user")
	private User luser;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "selections", columnDefinition = "jsonb")
	private Map<String, String> selections = new HashMap<>();

	public Map<String, String> getSelections() {
		if (selections == null)
			selections = new HashMap<>();
		return selections;
	}
}
