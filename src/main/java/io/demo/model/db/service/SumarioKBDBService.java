package io.demo.model.db.service;

import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;

import io.demo.model.db.SumarioKBRepository;
import io.demo.model.kb.SumarioKB;
import jakarta.transaction.Transactional;

/**
 * Data access for {@link SumarioKB}.
 */
@Service
public class SumarioKBDBService {

	private final SumarioKBRepository repository;

	public SumarioKBDBService(SumarioKBRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public Optional<SumarioKB> findByKbeeid(String kbeeid) {
		return repository.findFirstByKbeeid(kbeeid);
	}

	/** sumarios of the sentencia with the given pjsfid */
	@Transactional
	public List<SumarioKB> findByPjsfid(String pjsfid) {
		return repository.findByPjsfid(pjsfid);
	}

	@Transactional
	public SumarioKB save(SumarioKB entity) {
		return repository.save(entity);
	}
}
