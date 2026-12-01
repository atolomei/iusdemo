package io.demo.web.detail;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.EnumLabel;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.demo.web.panel.DemoModelPanel;
import wktui.base.ModelPanel;

public class FalloResumenPanel extends DemoModelPanel<Sentencia> implements  FalloSection {

	private static final long serialVersionUID = 1L;

	private WebMarkupContainer textContainer;
	private Label text;
	
	public FalloResumenPanel(String id, IModel<Sentencia> model) {
		super(id, model);
		 
	}
	
	
	/**
	 * 
	 * 	 ⁠*Párrafo 1 (Contexto procesal y conflicto):* Indicá qué tribunal dicta la sentencia, qué recurso o acción resuelve, 
	 quién lo interpone y contra qué decisión previa. Resumí brevemente los hechos que originaron el litigio y el
	  eje central del debate jurídico.
	  
⁠  ⁠*Párrafo 2 (Fundamentos del tribunal):
  * Explicá la ratio decidendi (los argumentos centrales del tribunal para resolver como lo hizo), mencionando las normas citadas, los precedentes jurisprudenciales aplicados y por qué se aceptan o rechazan los agravios principales.


⁠  *Párrafo 3 (Parte resolutiva):* Indicá de forma exacta qué decidió el tribunal (si hizo lugar, rechazó, revocó o confirmó), qué ordenó hacer en consecuencia (ej. devolución de autos, condena) y cómo impuso las costas.
	
	
	 * 
	 */
	
	private static final String[] TITLES = { "CONTEXTO PROCESAL", "FUNDAMENTOS DEL TRIBUNAL", "PARTE RESOLUTIVA" };

	/**
	 * Splits the text into paragraphs. If there are exactly 3, adds titles and
	 * wraps each in a &lt;p&gt;. Otherwise returns the text unaltered.
	 */
	private static String formatParagraphs(String text) {
		if (text == null)
			return null;

		String[] parts = text.trim().split("\\s*(\\r?\\n)\\s*");
		java.util.List<String> paragraphs = new java.util.ArrayList<>();
		for (String part : parts) {
			if (!part.trim().isEmpty())
				paragraphs.add(part.trim());
		}
		if (paragraphs.size() != 3)
			return text;

		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < 3; i++) {
			
			if (i > 0)
				sb.append("<h4 class=\"mt-5\">").append(TITLES[i]).append("</h4>");
			else
				sb.append("<h4 class=\"mt-3\">").append(TITLES[i]).append("</h4>");
				
			sb.append(paragraphs.get(i));
		}
		return sb.toString();
	}

	public void onInitialize() {
		super.onInitialize();

		setOutputMarkupId(true);
	
		textContainer = new WebMarkupContainer("textContainer");
		add(textContainer);
		
		String texto;
		
		if (getModel().getObject().getResumen() == null || getModel().getObject().getResumen().getText() == null) {
			texto="no disponible";
		}
		else
			texto=getModel().getObject().getResumen().getText();

		/**Contexto procesal y conflicto
		Fundamentos del tribunal
		Parte resolutiva
		**/
		
		text = new Label("text", formatParagraphs(texto));
		text.setEscapeModelStrings(false);
		
		textContainer.add(text);
		
	}
	

}
