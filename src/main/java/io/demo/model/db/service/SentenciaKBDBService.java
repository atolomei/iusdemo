package io.demo.model.db.service;

import java.util.Optional;

import org.springframework.stereotype.Service;

import io.demo.model.db.SentenciaKBRepository;
import io.demo.model.kb.SentenciaKB;
import jakarta.transaction.Transactional;

/**
 * Data access for {@link SentenciaKB}.
 */
@Service
public class SentenciaKBDBService {

	private final SentenciaKBRepository repository;

	public SentenciaKBDBService(SentenciaKBRepository repository) {
		this.repository = repository;
	}

	@Transactional
	public Optional<SentenciaKB> findByPjsfid(String pjsfid) {
		return repository.findFirstByPjsfid(pjsfid);
	}

	@Transactional
	public SentenciaKB save(SentenciaKB entity) {
		return repository.save(entity);
	}
}
