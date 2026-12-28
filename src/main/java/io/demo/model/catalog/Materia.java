package io.demo.model.catalog;

import java.io.Serializable;
import java.util.Objects;

/**
 * Legal subject (materia, e.g. "Derecho penal"), a root of the thesaurus of the
 * KBEE RAG Server ({@code /api/thesaurus/roots}). Plain in-memory class, not
 * persisted.
 */
public class Materia implements Serializable {

	private static final long serialVersionUID = 1L;

	/** id of the "Todos" option (no subject constraint) */
	public static final String TODOS_ID = "";

	/** "Todos": no constraint on the subject */
	public static final Materia TODOS = new Materia(TODOS_ID, "Todos");

	private final String id;
	private final String label;
	
	/** DataSet (master catalog) */
	public final static String DataSetAlias = "voz";

	/** Classifier applying the DataSet to the document: used in ApiSearch */
	public final static String ClassifierAlias = "voz";

	
	public Materia(String id, String label) {
		this.id = id;
		this.label = label;
	}

	public String getId() {
		return id;
	}

	public String getLabel() {
		return label;
	}

	public boolean isTodos() {
		return TODOS_ID.equals(id);
	}

	/** default selection for the selector */
	public static Materia getDefault() {
		return TODOS;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (!(o instanceof Materia))
			return false;
		return Objects.equals(id, ((Materia) o).id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}

	@Override
	public String toString() {
		return label;
	}
}
