package io.demo.web.detail;

import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;
import org.apache.wicket.model.util.ListModel;

import io.demo.judicial.Juez;
import io.demo.judicial.Sentencia;
import io.demo.judicial.Tribunal;
import io.demo.model.User;
import io.demo.model.dev.FalloDev;
import io.demo.service.DTFormatter;
import io.demo.service.DateTimeService;
import io.demo.service.ServiceLocator;
import io.demo.web.panel.DemoModelPanel;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListView;

public class ContentMetadataPanel extends DemoModelPanel<Sentencia> {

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

	public ContentMetadataPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		container = new WebMarkupContainer("container");
		add(container);

		
		
		List<KV> list = new ArrayList<>();

		
		Tribunal t=getModel().getObject().getTribunal();
		if (t!=null) {
			list.add(new KV("Tribunal", t.getName().toUpperCase() ));
		}
		
	
		/**
		List<Juez> js = getModel().getObject().getJueces();
		
		if (js!=null && !js.isEmpty()) {
			StringBuilder sb = new StringBuilder();
			for (Juez j : js) {
				if (sb.length() > 0)
					sb.append(", ");
				sb.append(j.getFullName());
			}
			list.add(new KV("Jueces", sb.toString()));
		}
		**/

		OffsetDateTime fecha = getModel().getObject().getFecha();
		
		
		if (fecha != null) {
			DateTimeService dts = getDateTimeService();
			Optional<User> o_user = io.demo.web.WebSessionUser.get();
			
			if (o_user.isEmpty()) {
				list.add(new KV("Fecha", fecha.toLocalDate().toString()));
			}
			else {

				String ts = dts.format(fecha, o_user.get().getZoneId(), o_user.get().getLocale(),  DTFormatter.day_of_year_standard);
				list.add(new KV("Fecha", ts));
			}
			
		}

		
		/**
		getModel().getObject().getMetadatos().forEach((k, v) -> {

			// TODO AT VER COMO FILTRAR METADATA QUE NO SEA RELEVANTE PARA MOSTRAR EN EL PANEL
			if (! (k.toLowerCase().startsWith("página") || k.toLowerCase().startsWith("número saij") || k.toLowerCase().startsWith("tomo")
				)) {
				list.add(new KV(k, v));
			}
			
		});
		 **/
		
		ListView<KV> listView = new ListView<KV>("item", new ListModel<>(list)) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(org.apache.wicket.markup.html.list.ListItem<KV> item) {
				KV kv = item.getModelObject();
				//item.add(new Label("key", Model.of(kv.key)));
				item.add(new Label("value", Model.of(kv.value)));
			}
		};

		container.add(listView);

	}
	
	public DateTimeService getDateTimeService() {
		return (DateTimeService) ServiceLocator.getInstance().getBean(DateTimeService.class);
	}

}
