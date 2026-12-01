package io.demo.web.detail;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.EnumLabel;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.demo.web.panel.DemoModelPanel;
import wktui.base.ModelPanel;

public class FalloTextPanel extends DemoModelPanel<Sentencia>  implements FalloSection {

	private static final long serialVersionUID = 1L;

	private WebMarkupContainer textContainer;
	private Label text;
	
	public FalloTextPanel(String id, IModel<Sentencia> model) {
		super(id, model);
		 
	}
	
	public void onInitialize() {
		super.onInitialize();

		setOutputMarkupId(true);
	
		textContainer = new WebMarkupContainer("textContainer");
		add(textContainer);
		
		String t=getModel().getObject().getTexto().replaceAll(".\n", "<br/><br/>");
		t=t.replaceAll("\n", "<br/>");
		t=t.replaceAll(". VISTOS:", ".<br/>VISTOS:");
		
		
		
		
		text = new Label("text", t );
		
		text.setEscapeModelStrings(false);
		
		textContainer.add(text);
		
	}
	

}
