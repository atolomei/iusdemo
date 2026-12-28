package io.demo.web.search;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.apache.wicket.model.IModel;
import org.apache.wicket.model.Model;

import io.demo.model.RAGDocumento;
import io.wktui.struct.list.PagedDataSource;

/**
 * Simulated data source for the search results list (the real one comes
 * later). Honors the order selected in the {@link SearchListState}.
 */
public class SimulatedSearchSource implements PagedDataSource<RAGDocumento> {

	private static final long serialVersionUID = 1L;

	public static final int TOTAL = 537;

	private static final LocalDate BASE_DATE = LocalDate.of(2015, 1, 1);

	private final SearchListState state;

	public SimulatedSearchSource(SearchListState state) {
		this.state = state;
	}

	private static class Sim {
		int index;
		LocalDate date;
		String title;
	}

	@Override
	public long size() {
		return TOTAL;
	}

	@Override
	public List<RAGDocumento> fetch(long offset, long limit) {

		List<Sim> all = new ArrayList<Sim>(TOTAL);
		for (int i = 0; i < TOTAL; i++) {
			Sim s = new Sim();
			s.index = i;
			s.date = BASE_DATE.plusDays((i * 37L) % 3650);
			s.title = "Fallo " + TITLES[i % TITLES.length] + " c/ " + TITLES[(i * 7 + 3) % TITLES.length] + " (" + (i + 1) + ")";
			all.add(s);
		}

		SearchOrder order = state.getOrder() != null ? state.getOrder() : SearchOrder.RELEVANCE;
		switch (order) {
		case DATE_ASC:
			all.sort(Comparator.comparing((Sim s) -> s.date).thenComparingInt(s -> s.index));
			break;
		case DATE_DESC:
			all.sort(Comparator.comparing((Sim s) -> s.date).reversed().thenComparingInt(s -> s.index));
			break;
		case TITLE:
			all.sort(Comparator.comparing((Sim s) -> s.title));
			break;
		default:
			break; // relevance: index
		}

		int from = (int) Math.min(offset, all.size());
		int to = (int) Math.min(offset + limit, all.size());

		List<RAGDocumento> out = new ArrayList<RAGDocumento>();
		for (Sim s : all.subList(from, to)) {
			RAGDocumento d = new RAGDocumento("sim-" + s.index, s.title);
			d.setSubtitle("Fecha: " + s.date + "<br/>Tribunal simulado " + (s.index % 12 + 1));
			d.setRelevance(1000.0 - s.index);
			d.setQueryLevel(s.index % 3);
			out.add(d);
		}
		return out;
	}

	@Override
	public IModel<RAGDocumento> model(RAGDocumento item) {
		return Model.of(item);
	}

	private static final String[] TITLES = { "Gómez", "Pérez", "Rodríguez", "Fernández", "López", "Martínez", "Sánchez", "Romero", "Díaz", "Álvarez", "Torres", "Ruiz",
			"Ramírez", "Flores", "Acosta", "Benítez", "Medina", "Herrera", "Suárez", "Aguirre" };
}
