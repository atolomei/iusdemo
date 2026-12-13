package io.demo.markdown.web;

import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory store for the Markdown editor demo (dev only, lost on restart).
 */
final class MarkdownDemoStore {

	static final String SAMPLE_DOCUMENT = String.join("\n", //
			"# Contrato de locación de servicios profesionales", //
			"", //
			"**Partes:** *Estudio Ficticio Pérez & Asociados* (en adelante, \"el Estudio\") y "
					+ "*Compañía Imaginaria S.A.* (en adelante, \"la Cliente\").", //
			"", //
			"## Cláusula primera — Objeto", //
			"", //
			"El Estudio prestará asesoramiento jurídico en materia societaria conforme a lo dispuesto en "
					+ "[Ley 19.550, art. 1](kbee-content:LEY-19550-ART-1) y a la doctrina de "
					+ "[Fallo Ficticio c/ Ejemplo](kbee-content:FALLO-2023-0042).", //
			"", //
			"## Cláusula segunda — Honorarios", //
			"", //
			"| Concepto | Importe |", //
			"| --- | --- |", //
			"| Consulta inicial | $ 10.000 |", //
			"| Abono mensual | $ 50.000 |", //
			"", //
			"## Cláusula tercera — Obligaciones de la Cliente", //
			"", //
			"1. Proveer la documentación requerida.", //
			"2. Abonar los honorarios en término.", //
			"3. Informar cualquier cambio relevante.", //
			"", //
			"> Las partes constituyen domicilio en los indicados en el encabezado.", //
			"", //
			"Más información en [el sitio del Estudio](https://example.com/estudio).", //
			"", //
			"## Pruebas de seguridad", //
			"", //
			"- Enlace peligroso: [no debe navegar](javascript:alert(1))", //
			"- HTML inerte: <script>alert('x')</script> <b onclick=\"alert(1)\">texto</b>", //
			"");

	static final String SAMPLE_NOTES = String.join("\n", //
			"Notas internas del caso:", //
			"", //
			"- Revisar vencimiento del plazo.", //
			"- Ver [Resolución ficticia 12/2024](kbee-content:RES-12-2024).", //
			"");

	static final String REPLACEMENT_DOCUMENT = String.join("\n", //
			"# Acta de reunión (reemplazada por Ajax)", //
			"", //
			"Contenido cargado desde el servidor con `setMarkdown`.", //
			"", //
			"- Punto 1: aprobado.", //
			"- Punto 2: ver [Dictamen 7/2024](kbee-content:DICT-7-2024).", //
			"");

	private static final AtomicReference<String> MAIN = new AtomicReference<>(SAMPLE_DOCUMENT);
	private static final AtomicReference<String> NOTES = new AtomicReference<>(SAMPLE_NOTES);

	private MarkdownDemoStore() {
	}

	static String getMain() {
		return MAIN.get();
	}

	static String getNotes() {
		return NOTES.get();
	}

	static void save(String main, String notes) {
		MAIN.set(main == null ? "" : main);
		NOTES.set(notes == null ? "" : notes);
	}

	static void reset() {
		save(SAMPLE_DOCUMENT, SAMPLE_NOTES);
	}
}
