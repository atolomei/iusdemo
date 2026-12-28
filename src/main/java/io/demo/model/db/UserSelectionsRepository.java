package io.demo.model.db;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.UserSelections;

@Repository
public interface UserSelectionsRepository extends CrudRepository<UserSelections, Long> {

}
