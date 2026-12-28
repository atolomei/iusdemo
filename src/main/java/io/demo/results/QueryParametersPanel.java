package io.demo.results;

import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.model.IModel;
import org.apache.wicket.model.LoadableDetachableModel;

import io.demo.model.Query;
import io.demo.service.JudicialCatalogService;
import io.demo.service.ServiceLocator;
import wktui.base.BasePanel;

/**
 * Read-only vertical list with the parameters of a {@link Query}: consulta,
 * materia, período, juez and nivel de análisis. Catalog values that cannot be
 * resolved fall back to "Todos".
 */
public class QueryParametersPanel extends BasePanel {

	private static final long serialVersionUID = 1L;

	private static final String TODOS = "Todos";

	private IModel<Query> queryModel;

	public QueryParametersPanel(String id, IModel<Query> queryModel) {
		super(id);
		this.queryModel = queryModel;
	}

	@Override
	public void onDetach() {
		super.onDetach();
		if (queryModel != null)
			queryModel.detach();
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		add(new Label("query", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				String q = queryModel.getObject().getQuery();
				return (q != null) ? q : "";
			}
		}));

		add(new Label("subject", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				try {
					String label = getCatalogService().findMateria(queryModel.getObject().getSubjectId()).getLabel();
					return (label != null && !label.isBlank()) ? label : TODOS;
				} catch (Exception e) {
					return TODOS;
				}
			}
		}));

		add(new Label("daterange", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				try {
					return queryModel.getObject().resolveDateRange().getLabel();
				} catch (Exception e) {
					return TODOS;
				}
			}
		}));

		add(new Label("juez", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				try {
					String name = getCatalogService().findJuez(queryModel.getObject().getJuezId()).getApellidoNombre();
					return (name != null && !name.isBlank()) ? name : TODOS;
				} catch (Exception e) {
					return TODOS;
				}
			}
		}));

		add(new Label("reasoningeffort", new LoadableDetachableModel<String>() {
			private static final long serialVersionUID = 1L;

			@Override
			protected String load() {
				try {
					return ReasoningEffortOption.fromOrdinal(queryModel.getObject().getReasoningEffortOption()).getLabel();
				} catch (Exception e) {
					return TODOS;
				}
			}
		}));
	}

	protected JudicialCatalogService getCatalogService() {
		return (JudicialCatalogService) ServiceLocator.getInstance().getBean(JudicialCatalogService.class);
	}
}
