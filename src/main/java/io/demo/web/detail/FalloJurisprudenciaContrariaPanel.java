package io.demo.web.detail;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.demo.web.panel.DemoModelPanel;

public class FalloJurisprudenciaContrariaPanel extends DemoModelPanel<Sentencia> implements FalloSection {

	private static final long serialVersionUID = 1L;

	public FalloJurisprudenciaContrariaPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);
		add(new Label("text", "Jurisprudencia contraria"));
	}
}
