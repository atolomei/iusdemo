package io.demo.web.discussion.post;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import org.apache.wicket.AttributeModifier;
import org.apache.wicket.ajax.AjaxRequestTarget;
import org.apache.wicket.ajax.markup.html.AjaxLink;
import org.apache.wicket.markup.html.basic.Label;
import org.apache.wicket.markup.html.link.Link;
import org.apache.wicket.markup.html.list.ListItem;
import org.apache.wicket.markup.html.list.ListView;
import org.apache.wicket.model.Model;

import io.demo.discussion.model.DiscussionGroup;
import wktui.base.BasePanel;

/**
 * Left panel of the {@link DiscussionGroupsHomePage}: "All" plus the discussion groups the
 * user belongs to. When one is clicked a {@link DiscussionGroupSelectEvent} is
 * fired (the page listens to it).
 */
public class DiscussionGroupsContainer extends BasePanel {

	private static final long serialVersionUID = 1L;

	/** row of the list; id null -> "All" */
	static class Entry implements Serializable {
		private static final long serialVersionUID = 1L;
		final String id;
		final String name;

		Entry(String id, String name) {
			this.id = id;
			this.name = name;
		}
	}

	private final List<DiscussionGroup> groups;
	private final List<Entry> entries = new ArrayList<Entry>();
	private String selectedId = null;

	public DiscussionGroupsContainer(String id, List<DiscussionGroup> groups) {
		super(id);
		this.groups = new ArrayList<DiscussionGroup>(groups);
		setOutputMarkupId(true);
	}

	/** ids of the groups of the user */
	public List<String> getGroupIds() {
		List<String> ids = new ArrayList<String>();
		for (Entry e : entries)
			if (e.id != null)
				ids.add(e.id);
		return ids;
	}

	public String getSelectedId() {
		return selectedId;
	}

	@Override
	public void onInitialize() {
		super.onInitialize();

		
		Link<Void> discussionHomeLink = new  Link<Void>("discussionHome") {
			private static final long serialVersionUID = 1L;

			@Override
			public void onClick() {
				setResponsePage(DiscussionGroupsHomePage.class);
			}
		};
		
		add(discussionHomeLink);

		add(new DiscussionGroupsNavDropDownToolbarItem("menu", io.wktui.nav.toolbar.ToolbarItem.Align.TOP_RIGHT));

		
		entries.add(new Entry(null, getLabel("all").getObject()));
		
		for (DiscussionGroup g : groups)
			entries.add(new Entry(g.getKbeeid(), g.getName()));

		add(new ListView<Entry>("groups", entries) {
			private static final long serialVersionUID = 1L;

			@Override
			protected void populateItem(ListItem<Entry> item) {
				final Entry e = item.getModelObject();

				AjaxLink<Void> link = new AjaxLink<Void>("link") {
					private static final long serialVersionUID = 1L;

					@Override
					public void onClick(AjaxRequestTarget target) {
						DiscussionGroupsContainer.this.onSelect(e, target);
					}
				};
				link.add(new AttributeModifier("class", new Model<String>() {
					private static final long serialVersionUID = 1L;

					@Override
					public String getObject() {
						boolean sel = (e.id == null) ? selectedId == null : e.id.equals(selectedId);
						return "list-group-item list-group-item-action" + (sel ? " active" : "");
					}
				}));
				link.add(new Label("name", e.name));
				item.add(link);
			}
		});
	}

	protected void onSelect(Entry e, AjaxRequestTarget target) {
		this.selectedId = e.id;
		target.add(this);
		fire(new DiscussionGroupSelectEvent(e.id, target));
	}
}
