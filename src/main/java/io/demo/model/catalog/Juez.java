package io.demo.model.catalog;

import java.io.Serializable;
import java.util.Objects;

/**
 * Judge, a member of the {@code juez} DataSet of the KBEE server
 * ({@code /api/pjsf/datasets/juez/values}). Plain in-memory class, not
 * persisted.
 */
public class Juez implements Serializable {

	private static final long serialVersionUID = 1L;

	/** id of the "Todos" option (no constraint on the judge) */
	public static final String TODOS_ID = "";

	/** "Todos": no constraint on the judge */
	public static final Juez TODOS = new Juez(TODOS_ID, "Todos", null, null);

	private final String id;
	private final String displayName;
	private final String nombre;
	private final String apellido;

	
	/** DataSet (master catalog): used to load the values */
	public final static String DataSetAlias = "juez";

	/** Classifier applying the DataSet to the document: used in ApiSearch */
	public final static String ClassifierAlias = "juez";
	
	/**
	 * @param displayName the KBEE value, e.g. "Roberto Héctor, Falistocco"; sent
	 *                    as is to the RAG server
	 */
	public Juez(String id, String displayName, String nombre, String apellido) {
		this.id = id;
		this.displayName = displayName;
		this.nombre = nombre;
		this.apellido = apellido;
	}

	public String getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getNombre() {
		return nombre;
	}

	public String getApellido() {
		return apellido;
	}
	
	public String getNombreApellido() {
		if (nombre == null && apellido == null) {
			return "";
		} else if (nombre == null) {
			return apellido;
		} else if (apellido == null) {
			return nombre;
		} else {
			return nombre + " " + apellido;
		}
	}

	public String getApellidoNombre() {
		if (nombre == null && apellido == null) {
			return (displayName != null) ? displayName : "";
		} else if (nombre == null) {
			return apellido;
		} else if (apellido == null) {
			return nombre;
		} else {
			return apellido + ", " + nombre;
		}
	}

	
	public boolean isTodos() {
		return TODOS_ID.equals(id);
	}

	/** name sent in the {@code judges} parameter of the RAG request (as is) */
	public String getRagName() {
		return displayName;
	}

	public static Juez getDefault() {
		return TODOS;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (!(o instanceof Juez))
			return false;
		return Objects.equals(id, ((Juez) o).id);
	}

	@Override
	public int hashCode() {
		return Objects.hashCode(id);
	}

	@Override
	public String toString() {
		return displayName;
	}
}
