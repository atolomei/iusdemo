package io.demo.judicial;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** In-memory (read only for clients) representation of a sumario. */
@Getter
@Setter
@NoArgsConstructor
public class Sumario implements Serializable {
	/** KBEE external id, e.g. "52783-5" */
	private String kbeeid;
	/** id of the parent sentencia */
	private String pjsfid;
	private String title;
	private List<Voz> voces = new ArrayList<>();
	private String text;
	private OffsetDateTime fecha;
	private String inferenceEngine;
	private TipoSumario tipo = TipoSumario.SUMARIO_GENERAL;
	/** jueces that voted in disidencia (only for VOTO_DISIDENCIA) */
	private List<Juez> jueces = new ArrayList<>();

	/** materias: first level of each "Voz" (e.g. "Derecho penal") */
	private List<String> materias = new ArrayList<>();

	/** materias separated by commas */
	public String getMateriasText() {
		return materias == null ? "" : String.join(", ", materias);
	}

	public boolean isVotoDisidencia() {
		return tipo == TipoSumario.VOTO_DISIDENCIA;
	}
}
