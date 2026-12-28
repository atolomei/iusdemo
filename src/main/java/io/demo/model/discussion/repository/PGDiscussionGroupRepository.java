package io.demo.model.discussion.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.discussion.entity.PGDiscussionGroup;

@Repository
public interface PGDiscussionGroupRepository extends CrudRepository<PGDiscussionGroup, Long> {

	Optional<PGDiscussionGroup> findByKbeeid(String kbeeid);

	List<PGDiscussionGroup> findAllByOrderByIdAsc();
}
