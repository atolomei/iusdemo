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

import io.demo.judicial.Sentencia;
import io.demo.judicial.Sumario;
import io.demo.web.panel.DemoModelPanel;

public class FalloVotoDisidenciaPanel extends DemoModelPanel<Sentencia> implements FalloSection {

	private static final long serialVersionUID = 1L;

	public FalloVotoDisidenciaPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		List<Sumario> list = getModel().getObject().getVotosDisidencia();
		if (list == null)
			list = new ArrayList<>();

		WebMarkupContainer nodataContainer = new WebMarkupContainer("nodataContainer");
		nodataContainer.add(new Label("nodata", Model.of("no hay información")));
		nodataContainer.setVisible(list.isEmpty());
		add(nodataContainer);

		add(new ListView<Sumario>("sumarios", new ListModel<>(list)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Sumario> item) {
				Sumario s = item.getModelObject();
				
				String title = s.getTitle();
				
				if (title != null && title.endsWith("."))
					title = title.substring(0, title.length() - 1);
				
				String subject = s.getMateriasText();
				
				Label subjectLabel = new Label("subject", Model.of(subject));
				WebMarkupContainer subjectContainer = new WebMarkupContainer("subjectContainer");
				subjectContainer.add(subjectLabel);
				subjectContainer.setVisible(subject != null && !subject.isEmpty());
				item.add(subjectContainer);
				
		
				String juez = s.getJueces().stream().map(j -> j.getFullName()).filter(n -> !n.isEmpty())
						.collect(java.util.stream.Collectors.joining(", "));
				
				Label juezLabel = new Label("juez", Model.of(juez));
				WebMarkupContainer juezContainer = new WebMarkupContainer("juezContainer");
				juezContainer.add(juezLabel);
				juezContainer.setVisible(juez != null && !juez.isEmpty());
				item.add(juezContainer);
		
				
				item.add(new Label("title", Model.of(title)));
				item.add((new Label("text", Model.of(s.getText()))).setEscapeModelStrings(false));
			}
		});
	}
}