package io.demo.web.detail;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.util.ListModel;

import io.demo.judicial.Referencia;
import io.demo.judicial.Sentencia;
import io.demo.web.panel.DemoModelPanel;

public class FalloReferenciasPanel extends DemoModelPanel<Sentencia> implements FalloSection {

	private static final long serialVersionUID = 1L;

	public FalloReferenciasPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		List<Referencia> all = getModel().getObject().getReferencias();
		List<Referencia> jurisprudenciales = new ArrayList<>();
		List<Referencia> normativas = new ArrayList<>();

		if (all != null) {
			for (Referencia r : all) {
				if (r.getTipo() == Referencia.Tipo.JURISPRUDENCIA)
					jurisprudenciales.add(r);
				else if (r.getTipo() == Referencia.Tipo.NORMA)
					normativas.add(r);
			}
		}

		addNoData("nodataJurisContainer", "nodataJuris", jurisprudenciales.isEmpty());
		addNoData("nodataNormContainer", "nodataNorm", normativas.isEmpty());

		WebMarkupContainer pc = new WebMarkupContainer("jurisprudencialesContainer") {
			public boolean isVisible() {
				return !jurisprudenciales.isEmpty();
			}
		};
		
		
		add(pc);	
		pc.add(createListView("jurisprudenciales", jurisprudenciales));
		
		

		WebMarkupContainer nc = new WebMarkupContainer("normativasContainer") {
			public boolean isVisible() {
				return !normativas.isEmpty();
			}
		};
		
		add(nc);
		nc.add(createListView("normativas", normativas));
	
	
	
	}

	private void addNoData(String containerId, String labelId, boolean empty) {
		WebMarkupContainer c = new WebMarkupContainer(containerId);
		c.add(new Label(labelId, Model.of("no hay información")));
		c.setVisible(empty);
		add(c);
	}

	private ListView<Referencia> createListView(String id, List<Referencia> list) {
		return new ListView<Referencia>(id, new ListModel<>(list)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Referencia> item) {
				Referencia r = item.getModelObject();
				//item.add(new Label("title", Model.of(r.getTipo() != null ? r.getTipo().name() : "")));
				item.add(new Label("text", Model.of(r.getText())));
				Label context = new Label("context", Model.of(r.getContext()));
				context.setVisible(r.getContext() != null && !r.getContext().isBlank() && !r.getContext().trim().equals(r.getText() != null ? r.getText().trim() : null));
				item.add(context);
			}
		};
	}
}