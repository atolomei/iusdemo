package io.demo.web.detail;

import org.apache.wicket.model.IModel;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.demo.web.panel.DemoModelPanel;

import java.util.Map;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.panel.Panel;

public class ContentHeaderPanel extends DemoModelPanel<Sentencia> {

	private static final long serialVersionUID = 1L;

	private WebMarkupContainer titleContainer;
	private Label title;
	private WebMarkupContainer subtitleContainer;
	private Label subtitle;

	private Panel metadata;

	public ContentHeaderPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	public void onInitialize() {
		super.onInitialize();

		setOutputMarkupId(true);

		titleContainer = new WebMarkupContainer("titleContainer");
		add(titleContainer);

		title = new Label("title", getModel().getObject().getCaratula());
		titleContainer.add(title);

		subtitleContainer = new WebMarkupContainer("subtitleContainer");
		add(subtitleContainer);
		subtitleContainer.setVisible(false);
		//subtitleContainer.setVisible(getModel().getObject().getSubtitle() != null && !getModel().getObject().getSubtitle().isEmpty());
		subtitle = new Label("subtitle", "");
		subtitleContainer.add(subtitle);

		metadata = new ContentMetadataPanel("metadata", getModel());
		//metadata.setVisible(getModel().getObject().getMetadatos() != null && !getModel().getObject().getMetadatos().isEmpty());
		add(metadata);

	}
}
