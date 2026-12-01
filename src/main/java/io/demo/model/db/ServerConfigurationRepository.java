package io.demo.model.db;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.ServerConfiguration;

@Repository
public interface ServerConfigurationRepository extends CrudRepository<ServerConfiguration, Long> {

}
