package io.demo.web.detail;

import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;
import org.apache.wicket.model.Model;

import io.demo.Logger;
import io.demo.judicial.Sentencia;
import io.demo.model.PJSFSentencia;
import io.demo.model.PJSFSumario;
import io.demo.service.PJSFSentenciaService;
import io.demo.service.ServiceLocator;
import io.demo.web.panel.DemoModelPanel;

/**
 * Sumarios of the fallo as published on the PJSF portal, displayed the same way
 * as in the AnalysisPanel (title + text).
 */
public class FalloSumariosPJSFPanel extends DemoModelPanel<Sentencia> implements FalloSection {

	private static final long serialVersionUID = 1L;
	static private Logger logger = Logger.getLogger(FalloSumariosPJSFPanel.class.getName());
	private static final String NO_INFO = "no hay información";

	private String error;

	private final IModel<List<PJSFSumario>> sumariosModel = new LoadableDetachableModel<List<PJSFSumario>>() {
		private static final long serialVersionUID = 1L;

		@Override
		protected List<PJSFSumario> load() {
			error = null;
			List<PJSFSumario> list = new ArrayList<>();
			Sentencia s = FalloSumariosPJSFPanel.this.getModel().getObject();
			String sid = s != null ? s.getPjsfid() : null;
			if (sid == null || sid.isBlank())
				return list;
			try {
				io.demo.model.User user = io.demo.web.WebSessionUser.get().orElse(null);
				PJSFSentencia p = getPJSFSentenciaService().getSentencia(sid, user).orElse(null);
				if (p != null && p.getSumarios() != null)
					list.addAll(p.getSumarios());
			} catch (Exception e) {
				logger.error(e, "could not retrieve the PJSF sentencia " + sid);
				error = "No se pudo obtener el documento (servidor externo no disponible)";
			}
			return list;
		}
	};

	public FalloSumariosPJSFPanel(String id, IModel<Sentencia> model) {
		super(id, model);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();
		setOutputMarkupId(true);

		WebMarkupContainer nodataContainer = new WebMarkupContainer("nodataContainer") {
			private static final long serialVersionUID = 1L;

			@Override
			protected void onConfigure() {
				super.onConfigure();
				setVisible(sumariosModel.getObject().isEmpty());
			}
		};
		nodataContainer.add(new Label("nodata", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				sumariosModel.getObject();
				return error != null ? error : NO_INFO;
			}
		}));
		add(nodataContainer);

		add(new ListView<PJSFSumario>("sumarios", sumariosModel) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<PJSFSumario> item) {
				PJSFSumario sumario = item.getModelObject();
				List<String> voces = sumario.getVoces() == null ? new ArrayList<>() : sumario.getVoces();
				String title = sumario.getTitle() != null ? sumario.getTitle() : String.join(". ", voces);
				item.add(new Label("title", Model.of(title)));
				Label text = new Label("text", Model.of(sumario.getTexto() != null ? sumario.getTexto() : ""));
				text.setEscapeModelStrings(false);
				item.add(text);
			}
		});
	}

	@Override
	public void onDetach() {
		sumariosModel.detach();
		super.onDetach();
	}

	protected PJSFSentenciaService getPJSFSentenciaService() {
		return (PJSFSentenciaService) ServiceLocator.getInstance().getBean(PJSFSentenciaService.class);
	}
}
