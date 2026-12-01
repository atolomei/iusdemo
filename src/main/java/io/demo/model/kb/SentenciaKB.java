package io.demo.model.kb;

import java.time.OffsetDateTime;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import io.demo.model.DemoDBObject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sentencia retrieved from the KBEE server. The full KBEE document is kept in
 * {@code jsonsentencia}; the other columns are a minimal denormalized copy.
 */
@Entity
@Table(name = "sentenciakb")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(Include.NON_NULL)
public class SentenciaKB extends DemoDBObject {

	/** KBEE server id (externalId for sumarios: "52783-5") */
	@Column(name = "kbeeid", length = 64)
	private String kbeeid;

	/** PJSF document id (for sumarios: the id of the parent sentencia) */
	@Column(name = "pjsfid", length = 64)
	private String pjsfid;
	
	@Column(name = "caratula", length = 2048)
	private String caratula;

	@Column(name = "texto", columnDefinition = "text")
	private String texto;

	@Column(name = "resumen", columnDefinition = "text")
	private String resumen;

	@Column(name = "resumeninference", length = 64)
	private String resumeninference;

	@Column(name = "fecha")
	private OffsetDateTime fecha;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "jsonsentencia", columnDefinition = "jsonb")
	private String jsonsentencia;
	
	
}
