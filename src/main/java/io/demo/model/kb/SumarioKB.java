package io.demo.model.kb;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import io.demo.judicial.TipoSumario;
import io.demo.model.DemoDBObject;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sumario retrieved from the KBEE server. {@code kbeeid} is the composite
 * externalId (e.g. "52783-5") and {@code pjsfid} the id of the parent
 * sentencia (e.g. "52783").
 * <p>
 * There are two types of sumarios ({@link TipoSumario}): general, and the one
 * generated for every "voto en disidencia". The type is extracted from the
 * classifier "Tipo Sumario" (value "Disidencia"). For dissenting votes,
 * {@code jueces} holds the jueces that voted in disidencia (classifier "Juez").
 * </p>
 */
@Entity
@Table(name = "sumariokb")
@Getter
@Setter
@NoArgsConstructor
@JsonInclude(Include.NON_NULL)
public class SumarioKB  extends DemoDBObject {

	/** KBEE server id (externalId for sumarios: "52783-5") */
	@Column(name = "kbeeid", length = 64)
	private String kbeeid;

	/** PJSF document id (for sumarios: the id of the parent sentencia) */
	@Column(name = "pjsfid", length = 64)
	private String pjsfid;
	
	@Column(name = "texto", columnDefinition = "text")
	private String texto;

	@Column(name = "inference", length = 64)
	private String inference;

	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "jsontexto", columnDefinition = "jsonb")
	private String jsontexto;

	@Enumerated(EnumType.STRING)
	@Column(name = "tipo", length = 32, nullable = false)
	private TipoSumario tipo = TipoSumario.SUMARIO_GENERAL;

	/** JSON list of {name, lastname} of the jueces that voted in disidencia */
	@JdbcTypeCode(SqlTypes.JSON)
	@Column(name = "jueces", columnDefinition = "jsonb")
	private String jueces;

}
