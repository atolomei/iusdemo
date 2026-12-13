package io.demo.discussion.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class DiscussionGroup implements Serializable {
	private static final long serialVersionUID = 1L;

	private String kbeeid;
	private String name;
	private String description;
	private boolean active;
	private String memberGroupId;
	private String adminGroupId;
	private List<DiscussionUser> members = new ArrayList<>();
	private List<DiscussionUser> administrators = new ArrayList<>();

	public DiscussionGroup copy() {
		DiscussionGroup g = new DiscussionGroup();
		g.kbeeid = kbeeid;
		g.name = name;
		g.description = description;
		g.active = active;
		g.memberGroupId = memberGroupId;
		g.adminGroupId = adminGroupId;
		members.forEach(u -> g.members.add(u.copy()));
		administrators.forEach(u -> g.administrators.add(u.copy()));
		return g;
	}
}
