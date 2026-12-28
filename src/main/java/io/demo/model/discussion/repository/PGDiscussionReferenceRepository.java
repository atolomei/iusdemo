package io.demo.model.discussion.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.discussion.entity.PGDiscussionReference;

@Repository
public interface PGDiscussionReferenceRepository extends CrudRepository<PGDiscussionReference, Long> {

	List<PGDiscussionReference> findByPostIdInOrderByIdAsc(Collection<Long> postIds);
}
