package io.demo.model.db;

import java.util.Optional;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.kb.SentenciaKB;

@Repository
public interface SentenciaKBRepository extends CrudRepository<SentenciaKB, Long> {

	Optional<SentenciaKB> findFirstByPjsfid(String pjsfid);

}
