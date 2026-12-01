package io.demo.web.panel;

import org.apache.wicket.model.IModel;

import io.demo.model.dev.FalloDevService;
import io.demo.service.ServiceLocator;
import wktui.base.ModelPanel;

public class DemoModelPanel<T> extends ModelPanel<T> {

	private static final long serialVersionUID = 1L;




	public DemoModelPanel(String id, IModel<T> model) {
		super(id, model);
		// TODO Auto-generated constructor stub
	}

	
	

	public FalloDevService getFalloDevService() {
		return (FalloDevService) ServiceLocator.getInstance().getBean(FalloDevService.class);
	}

	
}
