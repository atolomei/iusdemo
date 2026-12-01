package io.demo.web.detail;

import java.util.Arrays;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.demo.web.panel.DemoModelPanel;

/**
 * Sidebar with the list of Panel. 
 * The selected Panel is highlighted.
 */

public class SideBarPanel extends DemoModelPanel<Sentencia> {

	private static final long serialVersionUID = 1L;
	
	private final IModel<FalloSectionType> current;
	private ListView<FalloSectionType> sections;
	
	public SideBarPanel(String id, IModel<Sentencia> model, IModel<FalloSectionType> current) {
		super(id, model);
		this.current = current;
	}

	public void onInitialize() {
		super.onInitialize();

		setOutputMarkupId(true);


		io.demo.model.User user = io.demo.web.WebSessionUser.get().orElse(null);
		io.demo.model.db.service.ServerConfigurationDBService cfg = (io.demo.model.db.service.ServerConfigurationDBService) io.demo.service.ServiceLocator
				.getInstance().getBean(io.demo.model.db.service.ServerConfigurationDBService.class);

		List<FalloSectionType> enabledSections = Arrays.stream(FalloSectionType.values())
				.filter(section -> cfg.isSectionEnabled(section, user))
				.toList();
		
				
		sections = new ListView<FalloSectionType>("sections",enabledSections) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<FalloSectionType> item) {

				final FalloSectionType section = item.getModelObject();

				AjaxLink<Void> link = new AjaxLink<Void>("link") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						SideBarPanel.this.fire(new SectionAjaxEvent(section, target));
					}
				};

				link.add(new AttributeModifier("class", new Model<String>() {
					private static final long serialVersionUID = 1L;

					@Override
					public String getObject() {
						return " list-group-item-action " + (section == current.getObject() ? " active" : "");
					}
				}));

				link.add(new Label("label", section.getLabel()));
				item.add(link);
			}
		};

		add(sections);
	
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (current != null)
			current.detach();
	}
}

