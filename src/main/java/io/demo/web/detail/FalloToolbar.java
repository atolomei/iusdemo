package io.demo.web.detail;

import java.util.List;

import org.apache.wicket.model.IModel;

import io.demo.judicial.Sentencia;
import io.demo.model.dev.FalloDev;
import io.wktui.nav.toolbar.Toolbar;
import io.wktui.nav.toolbar.ToolbarItem;


/**
 * 
 *  One | Two  columns
 *  
 *  fal fa-table-columns
 *  fal fa-rectangle
 *  
 *  far fa-ellipsis-h
 *  
 *  - sections
 *  - share
 *  
 * 
 * 
 */
public class FalloToolbar extends Toolbar {

	private static final long serialVersionUID = 1L;

	private IModel<Sentencia> model;
	
	public FalloToolbar(String id, IModel<Sentencia> model, List<ToolbarItem> list) {
		super(id, list);

		this.model = model;
	}

	
	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);
	}
	
	
	public IModel<Sentencia> getModel() {
		return model;
	}

	
	@Override
	public void onDetach() {
		super.onDetach();
		if (model != null) {
			model.detach();
		}
	}




	


}
