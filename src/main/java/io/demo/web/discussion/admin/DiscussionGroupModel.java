package io.demo.web.discussion.admin;

import org.apache.wicket.model.IModel;

import io.demo.discussion.model.DiscussionGroup;
import io.demo.discussion.service.DiscussionDataService;
import io.demo.service.ServiceLocator;

/**
 * Detachable model of a {@link DiscussionGroup}. Only the kbeeid is kept after
 * detach; the group is reloaded from the {@link DiscussionDataService} on demand.
 */
public class DiscussionGroupModel implements IModel<DiscussionGroup> {

	private static final long serialVersionUID = 1L;

	private String kbeeid;
	private transient DiscussionGroup object;

	public DiscussionGroupModel(DiscussionGroup group) {
		setObject(group);
	}

	@Override
	public DiscussionGroup getObject() {
		if (this.object == null && this.kbeeid != null)
			this.object = getAteneoDataService().getDiscussionGroup(this.kbeeid).orElse(null);
		return this.object;
	}

	@Override
	public void setObject(DiscussionGroup group) {
		this.object = group;
		this.kbeeid = (group != null) ? group.getKbeeid() : null;
	}

	@Override
	public void detach() {
		this.object = null;
	}

	public String getKbeeid() {
		return this.kbeeid;
	}

	private static DiscussionDataService getAteneoDataService() {
		return (DiscussionDataService) ServiceLocator.getInstance().getBean(DiscussionDataService.class);
	}
}
