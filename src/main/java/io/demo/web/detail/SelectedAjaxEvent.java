package io.demo.web.detail;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.wktui.event.SimpleAjaxWicketEvent;

/**
 * Fired when a section (panel) is selected in a Fallo page. The event name is
 * the name of the {@link FalloSectionType}.
 */
public class SelectedAjaxEvent extends SimpleAjaxWicketEvent {


	public SelectedAjaxEvent(AjaxRequestTarget target) {
		super("selected", target);
	}

}
