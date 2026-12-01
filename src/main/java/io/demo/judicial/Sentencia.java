package io.demo.judicial;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * In-memory (read only for clients) representation of a sentencia. It is
 * populated dynamically from the JSON stored in table {@code sentenciakb}.
 */
@Getter
@Setter
@NoArgsConstructor
public class Sentencia  implements Serializable {
	
	
	private static final long serialVersionUID = 1L;
	
	private String pjsfid;
	private String kbeeid;
	private String caratula;
	/** HTML */
	private String texto;
	private OffsetDateTime fecha;
	private Tribunal tribunal;
	private List<Juez> jueces = new ArrayList<>();
	private List<VotoJuez> votos = new ArrayList<>();
	private List<Sumario> sumarios = new ArrayList<>();
	private List<Referencia> referencias = new ArrayList<>();
	private Resumen resumen;
	/** Cita, Resolución, Número CUIJ, Número SAIJ, Tomo Año, etc. */
	private Map<String, String> metadatos = new LinkedHashMap<>();

	public List<Sumario> getSumariosGenerales() {
		List<Sumario> list = new ArrayList<>();
		if (sumarios != null)
			for (Sumario s : sumarios)
				if (!s.isVotoDisidencia())
					list.add(s);
		return list;
	}

	public List<Sumario> getVotosDisidencia() {
		List<Sumario> list = new ArrayList<>();
		if (sumarios != null)
			for (Sumario s : sumarios)
				if (s.isVotoDisidencia())
					list.add(s);
		return list;
	}
}



/**



    ALTER TABLE sumariokb ADD COLUMN tipo varchar(32) NOT NULL DEFAULT 'SUMARIO_GENERAL';
	ALTER TABLE sumariokb ADD COLUMN jueces jsonb;
	ALTER TABLE sumariokb ADD CONSTRAINT sumariokb_tipo_chk CHECK (tipo IN ('SUMARIO_GENERAL','VOTO_DISIDENCIA'));
	CREATE INDEX idx_sumariokb_pjsfid_tipo ON sumariokb (pjsfid, tipo);
	
	
	
**/