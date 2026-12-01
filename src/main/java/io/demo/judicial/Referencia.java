package io.demo.judicial;

import java.io.Serializable;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Reference to a norm or to other jurisprudence cited by a {@link Sentencia}.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Referencia implements Serializable {

	public enum Tipo {
		NORMA, JURISPRUDENCIA
	}

	private Tipo tipo;
	/** text of the reference, e.g. "artículo 53 de la ley 24240" */
	private String text;
	/** optional context/quote where it is cited */
	private String context;
}
