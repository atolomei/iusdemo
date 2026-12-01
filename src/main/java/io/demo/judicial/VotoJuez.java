package io.demo.judicial;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Vote of a {@link Juez} in a {@link Sentencia}. */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class VotoJuez implements Serializable {

	private static final long serialVersionUID = 1L;
	public enum Sentido {
		AFIRMATIVA, NEGATIVA, OTRO
	}

	private Juez juez;
	private Sentido sentido;
	private boolean disidencia;
}
