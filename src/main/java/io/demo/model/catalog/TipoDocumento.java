package io.demo.model.catalog;

import java.io.Serializable;
import java.util.Objects;

/**
 * Document type, a member of the {@code tipodocumento} DataSet of the KBEE
 * server ({@code /api/pjsf/datasets/tipodocumento/values}). Plain in-memory
 * class, not persisted.
 */
public class TipoDocumento implements Serializable {

	private static final long serialVersionUID = 1L;

	/** id of the "Todos" option (every supported type) */
	public static final String TODOS_ID = "";

	/** "Todos": every supported type */
	public static final TipoDocumento TODOS = new TipoDocumento(TODOS_ID, "Todos", "Todos");

	/** DataSet (master catalog): used to load the values */
	public final static String DataSetAlias = "tipo";

	/** Classifier applying the DataSet to the document: used in ApiSearch */
	public final static String ClassifierAlias = "tipodocumento";

	private final String id;
	private final String name;
	private final String label;

	/**
	 * @param name  the KBEE value, e.g. "Fallo"
	 * @param label text displayed on the selector, e.g. "Fallos"
	 */
	public TipoDocumento(String id, String name, String label) {
		this.id = id;
		this.name = name;
		this.label = label;
	}

	public String getId() {
		return id;
	}

	public String getName() {
		return name;
	}

	public String getLabel() {
		return label;
	}

	public boolean isTodos() {
		return TODOS_ID.equals(id);
	}

	public static TipoDocumento getDefault() {
		return TODOS;
	}

	@Override
	public boolean equals(Object o) {
		if (this == o)
			return true;
		if (!(o instanceof TipoDocumento))
			return false;
		return Objects.equals(id, ((TipoDocumento) o).id);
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
