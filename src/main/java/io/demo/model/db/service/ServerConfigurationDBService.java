package io.demo.model.db.service;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.repository.CrudRepository;
import org.springframework.stereotype.Service;

import io.demo.model.ObjectState;
import io.demo.model.ServerConfiguration;
import io.demo.model.User;
import io.demo.service.Settings;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import jakarta.transaction.Transactional;

/**
 * Data management of the {@link ServerConfiguration}. The configuration is
 * always the first row of the table (lowest id).
 */
@Service
public class ServerConfigurationDBService extends DBService<ServerConfiguration, Long> {

	/** cached snippets, used on every page render */
	private volatile ServerConfiguration cached;
	private volatile boolean loaded = false;

	public ServerConfigurationDBService(CrudRepository<ServerConfiguration, Long> repository, Settings settings) {
		super(repository, settings);
	}

	@PostConstruct
	protected void onInitialize() {
		DBService.register(ServerConfiguration.class, this);
	}

	/** Returns the first row (lowest id), or empty if none. */
	@Transactional
	public Optional<ServerConfiguration> getConfiguration() {
		CriteriaBuilder cb = getEntityManager().getCriteriaBuilder();
		CriteriaQuery<ServerConfiguration> cq = cb.createQuery(ServerConfiguration.class);
		Root<ServerConfiguration> root = cq.from(ServerConfiguration.class);
		cq.select(root).orderBy(cb.asc(root.get("id")));
		List<ServerConfiguration> list = getEntityManager().createQuery(cq).setMaxResults(1).getResultList();
		return list.stream().findFirst();
	}

	/**
	 * Returns a cached, detached copy of the configuration (never null: an empty
	 * one if there is no row).
	 */
	public ServerConfiguration getCachedConfiguration() {
		if (!loaded) {
			synchronized (this) {
				if (!loaded) {
					cached = getConfiguration().map(c -> {
						ServerConfiguration copy = new ServerConfiguration();
						copy.setId(c.getId());
						copy.setName(c.getName());
						copy.setTagline(c.getTagline());
						copy.setAnalytics(c.getAnalytics());
						copy.setMatomo(c.getMatomo());
						copy.setOrganization(c.getOrganization());
						copy.setReasoningEffortDefault(c.getReasoningEffortDefault());
						copy.setDateRangeDefault(c.getDateRangeDefault());
						copy.setSearchTypeDefault(c.getSearchTypeDefault());
						copy.setUseExternalUrl(c.getUseExternalUrl());
						copy.setShowResumen(c.getShowResumen());
						copy.setShowInformacion(c.getShowInformacion());
						copy.setShowVotoDisidencia(c.getShowVotoDisidencia());
						copy.setShowReferencias(c.getShowReferencias());
						copy.setShowSumarios(c.getShowSumarios());
						copy.setAdminUseExternalUrl(c.getAdminUseExternalUrl());
						copy.setAdminShowResumen(c.getAdminShowResumen());
						copy.setAdminShowInformacion(c.getAdminShowInformacion());
						copy.setAdminShowVotoDisidencia(c.getAdminShowVotoDisidencia());
						copy.setAdminShowReferencias(c.getAdminShowReferencias());
						copy.setAdminShowSumarios(c.getAdminShowSumarios());
						copy.setShowSumariosPJSF(c.getShowSumariosPJSF());
						copy.setAdminShowSumariosPJSF(c.getAdminShowSumariosPJSF());
						return copy;
					}).orElse(new ServerConfiguration());
					loaded = true;
				}
			}
		}
		return cached;
	}

	/** true if the user is root or has the ADMIN role */
	public boolean isAdminOrRoot(User u) {
		if (u == null)
			return false;
		UserDBService us = (UserDBService) io.demo.service.ServiceLocator.getInstance().getBean(UserDBService.class);
		return us.isRoot(u) || us.isAdmin(u);
	}

	/** use the external detail source (admin/root get the admin flag) */
	public boolean isUseExternalUrl(User u) {
		ServerConfiguration c = getCachedConfiguration();
		return isAdminOrRoot(u) ? Boolean.TRUE.equals(c.getAdminUseExternalUrl()) : Boolean.TRUE.equals(c.getUseExternalUrl());
	}

	/** whether the section is enabled for the user (TEXTO is always enabled) */
	public boolean isSectionEnabled(io.demo.web.detail.FalloSectionType section, User u) {
		ServerConfiguration c = getCachedConfiguration();
		boolean a = isAdminOrRoot(u);
		Boolean b;
		switch (section) {
		case RESUMEN:
			b = a ? c.getAdminShowResumen() : c.getShowResumen();
			break;
		case INFO:
			b = a ? c.getAdminShowInformacion() : c.getShowInformacion();
			break;
		case VOTO_DISIDENCIA:
			b = a ? c.getAdminShowVotoDisidencia() : c.getShowVotoDisidencia();
			break;
		case REFERENCIAS:
			b = a ? c.getAdminShowReferencias() : c.getShowReferencias();
			break;
		case SUMARIOS:
			b = a ? c.getAdminShowSumarios() : c.getShowSumarios();
			break;
		case SUMARIOS_PJSF:
			b = a ? c.getAdminShowSumariosPJSF() : c.getShowSumariosPJSF();
			break;
		default:
			return true;
		}
		return Boolean.TRUE.equals(b);
	}

	/** Creates or updates the single configuration row. */
	@Transactional
	public ServerConfiguration saveConfiguration(String name, String organization, String tagline, String analytics, String matomo,
			User user) {
		return saveConfiguration(name, organization, tagline, analytics, matomo, null, user, null, null);
	}

	/** Creates or updates the single configuration row, including the flags. */
	@Transactional
	public ServerConfiguration saveConfiguration(String name, String organization, String tagline, String analytics, String matomo,String defaultPassword,
			User user, ServerConfiguration flags, String llmDefault) {

		ServerConfiguration c = getConfiguration().orElse(null);
		OffsetDateTime now = OffsetDateTime.now();

		if (c == null) {
			c = new ServerConfiguration();
			c.setCreated(now);
			c.setState(ObjectState.PUBLISHED);
		}
		
		c.setLlmDefault(llmDefault!=null ? llmDefault : "qwen");
		
		c.setDefaultPassword(defaultPassword);
		c.setOrganization(organization);
		c.setName(name);
		c.setTagline(tagline);
		c.setAnalytics(blankToNull(analytics));
		c.setMatomo(blankToNull(matomo));
		if (flags != null) {
			if (flags.getReasoningEffortDefault() != null)
				c.setReasoningEffortDefault(flags.getReasoningEffortDefault());
			if (flags.getDateRangeDefault() != null)
				c.setDateRangeDefault(flags.getDateRangeDefault());
			c.setUseExternalUrl(flags.getUseExternalUrl());
			c.setShowResumen(flags.getShowResumen());
			c.setShowInformacion(flags.getShowInformacion());
			c.setShowVotoDisidencia(flags.getShowVotoDisidencia());
			c.setShowReferencias(flags.getShowReferencias());
			c.setShowSumarios(flags.getShowSumarios());
			c.setAdminUseExternalUrl(flags.getAdminUseExternalUrl());
			c.setAdminShowResumen(flags.getAdminShowResumen());
			c.setAdminShowInformacion(flags.getAdminShowInformacion());
			c.setAdminShowVotoDisidencia(flags.getAdminShowVotoDisidencia());
			c.setAdminShowReferencias(flags.getAdminShowReferencias());
			c.setAdminShowSumarios(flags.getAdminShowSumarios());
			c.setShowSumariosPJSF(flags.getShowSumariosPJSF());
			c.setAdminShowSumariosPJSF(flags.getAdminShowSumariosPJSF());
		}
		c.setLastModified(now);
		c.setLastModifiedUser(user);

		ServerConfiguration saved = getRepository().save(c);
		loaded = false;
		return saved;
	}

	private String blankToNull(String s) {
		return (s == null || s.isBlank()) ? null : s;
	}

	@Override
	public String toJSON() {
		return null;
	}

	@Override
	protected Class<ServerConfiguration> getEntityClass() {
		return ServerConfiguration.class;
	}
}
