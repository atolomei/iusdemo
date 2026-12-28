package io.demo.web.search;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.WebMarkupContainer;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.markup.html.panel.Fragment;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.Logger;
import io.demo.judicial.KbeeJudicialMapper;
import io.demo.judicial.Sentencia;
import io.demo.judicial.Sumario;
import io.demo.search.lexical.LexicalDocumento;
import io.demo.service.JudicialObjectService;
import io.demo.service.KbeeService;
import io.demo.service.ServiceLocator;
import io.demo.web.detail.FalloInfoPanel;
import io.demo.web.detail.FalloReferenciasPanel;
import io.demo.web.detail.FalloResumenPanel;
import io.demo.web.detail.FalloSumariosPanel;
import io.demo.web.detail.FalloVotoDisidenciaPanel;
import io.demo.web.panel.DemoModelPanel;
import io.wktui.error.AlertPanel;

/**
 * Expanded panel of a lexical search hit. The content of every tab is created the
 * first time it is selected; "Información" and "Sumarios" call the KBEE server.
 */
public class LexicalSearchItemExpandedPanel extends DemoModelPanel<LexicalDocumento> {

	private static final long serialVersionUID = 1L;

	static private Logger logger = Logger.getLogger(LexicalSearchItemExpandedPanel.class.getName());

	private static final String CONTENT = "content";

	private enum Tab {

		REFERENCIAS("Referencias"),
		RESUMEN("Resumen"),
		FRAGMENTOS("Fragmentos"), 
		INFORMACION("Información"), 
		SUMARIOS("Sumarios"), 
		VOTO_DISIDENCIA("Voto en Disidencia");

		final String label;

		Tab(String label) {
			this.label = label;
		}
	}

	private final Map<Tab, WebMarkupContainer> contents = new EnumMap<>(Tab.class);
	private Tab selected = Tab.RESUMEN;
	
	

	public LexicalSearchItemExpandedPanel(String id, IModel<LexicalDocumento> model) {
		super(id, model);
		setOutputMarkupId(true);
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new ListView<Tab>("tabs", visibleTabs()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Tab> item) {
				Tab tab = item.getModelObject();
				AjaxLink<Void> link = new AjaxLink<Void>("tab") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						select(tab);
						target.add(LexicalSearchItemExpandedPanel.this);
					}
				};
				link.add(AttributeModifier.append("class", () -> tab == selected ? "active" : ""));
				link.add(new Label("label", tab.label));
				item.add(link);
			}
		});

		select(Tab.INFORMACION);
	}

	private List<Tab> visibleTabs() {
	
		LexicalDocumento d = getModel().getObject();
		
		List<Tab> tabs = new ArrayList<>();
		
		if (d.getPjsfDocumentId() != null)
			tabs.add(Tab.INFORMACION);
		
		tabs.add(Tab.RESUMEN);
		
		if (!d.getSnippets().isEmpty())
			tabs.add(Tab.FRAGMENTOS);
		
		if (!d.getSumarioHrefs().isEmpty())
			tabs.add(Tab.SUMARIOS);
		
		tabs.add(Tab.VOTO_DISIDENCIA);
		tabs.add(Tab.REFERENCIAS);
		
		return tabs;
	}

	private void select(Tab tab) {
		selected = tab;
		WebMarkupContainer content = contents.get(tab);
		if (content == null) {
			try {
				content = create(tab);
				contents.put(tab, content);
			} catch (Exception e) {
				// not kept, so selecting the tab again retries
				logger.error(e);
				content = new AlertPanel<Void>(CONTENT, AlertPanel.DANGER, Model.of("No se pudo obtener la información del servidor."));
			}
		}
		addOrReplace(content);
	}

	
	private Sentencia sentencia;
	
	private WebMarkupContainer create(Tab tab) {
		switch (tab) {
		
		case FRAGMENTOS:
			return createSnippets();
		case INFORMACION:
			return new FalloInfoPanel(CONTENT, Model.of(loadSentencia()));
		case SUMARIOS:
			return new FalloSumariosPanel(CONTENT, Model.of(loadSumarios()));
		case VOTO_DISIDENCIA:
			return new FalloVotoDisidenciaPanel(CONTENT, Model.of(loadSentencia()));
	
		case REFERENCIAS:
			return new FalloReferenciasPanel(CONTENT, Model.of(loadSentencia()));
		
		default:
			return new FalloResumenPanel(CONTENT, Model.of(loadSentencia()));
			
			
			//return createResumen();
		}
	}

	private WebMarkupContainer createResumen() {
		String resumen = getModel().getObject().getResumen();
		Fragment f = new Fragment(CONTENT, "resumenFragment", this);
		f.add(new Label("text", resumen != null && !resumen.isBlank() ? resumen : "no hay información").setEscapeModelStrings(false));
		return f;
	}

	private WebMarkupContainer createSnippets() {
		Fragment f = new Fragment(CONTENT, "snippetsFragment", this);
		f.add(new ListView<String>("snippets", getModel().getObject().getSnippets()) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<String> item) {
				item.add(new Label("snippet", item.getModelObject()).setEscapeModelStrings(false));
			}
		});
		return f;
	}

	/** without the text and the sumarios, which the information tab does not use */
	private Sentencia loadSentencia() {
		
		if (sentencia != null)
			return sentencia;
		
		String id = getModel().getObject().getPjsfDocumentId();
		JudicialObjectService service = (JudicialObjectService) ServiceLocator.getInstance().getBean(JudicialObjectService.class);
		Sentencia s = service.getSentencia(id).orElseThrow(() -> new IllegalStateException("sentencia not found -> " + id));
		
		s.setTexto(null);
		s.setSumarios(new ArrayList<>());

		sentencia=s;
		return sentencia;
	}

	private Sentencia loadSumarios() {
		KbeeService service = (KbeeService) ServiceLocator.getInstance().getBean(KbeeService.class);
		KbeeJudicialMapper mapper = (KbeeJudicialMapper) ServiceLocator.getInstance().getBean(KbeeJudicialMapper.class);
		List<Sumario> list = new ArrayList<>();
		for (String href : getModel().getObject().getSumarioHrefs()) {
			String json = service.getFileJsonByHref(href);
			if (json == null)
				throw new IllegalStateException("sumario not available -> " + href);
			list.add(mapper.toSumario(json));
		}
		Sentencia s = new Sentencia();
		s.setSumarios(list);
		return s;
	}
}
