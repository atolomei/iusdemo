package io.demo.web.event;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.demo.model.catalog.Materia;
import io.wktui.event.SimpleAjaxWicketEvent;

/**
 * Fired by the ToolbarResults when the user changes the subject selector.
 */
public class SubjectOptionEvent extends SimpleAjaxWicketEvent {

	private final Materia option;

	public SubjectOptionEvent(Materia option, AjaxRequestTarget target) {
		super(null, target, null);
		this.option = option;
	}

	public Materia getOption() {
		return this.option;
	}

	@Override
	public String toString() {
		return getClass().getSimpleName() + "{ \"option\": \"" + getOption() + "\"}";
	}
}
