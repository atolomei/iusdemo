package io.demo.model.db;

import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Repository;

import io.demo.model.kb.SumarioKB;

@Repository
public interface SumarioKBRepository extends CrudRepository<SumarioKB, Long> {

	Optional<SumarioKB> findFirstByKbeeid(String kbeeid);

	List<SumarioKB> findByPjsfid(String pjsfid);

}
