package io.demo.web.detail;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;

import io.demo.model.dev.FalloDev;
import io.demo.web.panel.DemoModelPanel;

public class FalloCriteriosJuridicosPanel extends DemoModelPanel<FalloDev> implements FalloSection {

	private static final long serialVersionUID = 1L;

	public FalloCriteriosJuridicosPanel(String id, IModel<FalloDev> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);
		add(new Label("text", "Criterios jurídicos"));
	}
}
