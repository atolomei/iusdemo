package io.demo.web.detail;

import org.apache.wicket.ajax.AjaxRequestTarget;

import io.wktui.event.SimpleAjaxWicketEvent;

/**
 * Fired when a section (panel) is selected in a Fallo page. The event name is
 * the name of the {@link FalloSectionType}.
 */
public class SectionAjaxEvent extends SimpleAjaxWicketEvent {

	private final FalloSectionType section;

	public SectionAjaxEvent(FalloSectionType section, AjaxRequestTarget target) {
		super(section.name(), target);
		this.section = section;
	}

	public FalloSectionType getSection() {
		return section;
	}
}
