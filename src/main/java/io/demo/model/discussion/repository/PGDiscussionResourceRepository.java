package io.demo.model.discussion.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.discussion.entity.PGDiscussionResource;

@Repository
public interface PGDiscussionResourceRepository extends CrudRepository<PGDiscussionResource, Long> {

	List<PGDiscussionResource> findByPostIdInOrderByIdAsc(Collection<Long> postIds);
}
