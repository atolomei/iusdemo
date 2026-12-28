package io.demo.model.db;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.TokenUsage;

@Repository
public interface TokenUsageRepository extends CrudRepository<TokenUsage, Long> {

}
