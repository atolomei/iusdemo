package io.demo.web.detail;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.util.ListModel;

import io.demo.judicial.Juez;
import io.demo.judicial.Sentencia;
import io.demo.web.panel.DemoModelPanel;

public class FalloInfoPanel extends DemoModelPanel<Sentencia> implements FalloSection {

	private static final long serialVersionUID = 1L;

	private WebMarkupContainer container;

	private static class KV implements java.io.Serializable {
		private static final long serialVersionUID = 1L;
		public String key;
		public String value;

		public KV(String key, String value) {
			this.key = key;
			this.value = value;
		}
	}

	public FalloInfoPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		container = new WebMarkupContainer("container");
		add(container);

		List<KV> list = new ArrayList<>();

		Sentencia s = getModel().getObject();

		List<Juez> js = s.getJueces();
		if (js != null && !js.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			for (Juez j : js) {
				if (sb.length() > 0)
					sb.append(", ");
				sb.append(j.getFullName());
			}
			list.add(new KV("Jueces", sb.toString()));
		}

		//OffsetDateTime fecha = s.getFecha();
		//if (fecha != null) {
		//	list.add(new KV("Fecha", fecha.toLocalDate().toString()));
		//}

		if (s.getMetadatos() != null) {
			s.getMetadatos().forEach((k, v) -> {
					list.add(new KV(k, v));
			});
		}
		

		
		ListView<KV> listView = new ListView<KV>("item", new ListModel<>(list)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<KV> item) {
				KV kv = item.getModelObject();
				item.add(new Label("key", Model.of(kv.key)));
				item.add(new Label("value", Model.of(kv.value)));
			}
		};

		container.add(listView);
	}
}