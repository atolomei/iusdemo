package io.demo.web.detail;

/**
 * Sections (panels) that can be displayed in {@link DemoFalloPage}.
 */
public enum FalloSectionType {

	TEXTO("Texto", "contentText"),
	RESUMEN("Resumen", "contentResumen"),
	INFO("Información", "contentInfo"),

	REFERENCIAS("Referencias", "contentReferencias"),
	SUMARIOS_PJSF("Sumarios", "contentSumariosPJSF"),
	SUMARIOS("Sumarios (editados kbee)", "contentSumarios"),
	VOTO_DISIDENCIA("Voto en disidencia", "contentVotoDisidencia");

	//CRITERIOS_JURIDICOS("Criterios jurídicos", "contentCriteriosJuridicos"),
	//FUNDAMENTOS("Fundamentos", "contentFundamentos"),
	//RELACIONADOS("Fallos relacionados", "contentRelacionados"),
	//JURISPRUDENCIA_CONTRARIA("Jurisprudencia contraria", "contentJurisprudenciaContraria");

	
	private final String label;
	private final String markupId;

	private FalloSectionType(String label, String markupId) {
		this.label = label;
		this.markupId = markupId;
	}

	public String getLabel() {
		return label;
	}

	/** wicket:id of the slot in DemoFalloPage.html */
	public String getMarkupId() {
		return markupId;
	}

	public static FalloSectionType fromName(String name) {
		for (FalloSectionType t : values())
			if (t.name().equals(name))
				return t;
		return null;
	}
}
