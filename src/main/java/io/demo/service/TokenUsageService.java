package io.demo.service;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.TimeUnit;

import org.springframework.stereotype.Service;

import io.demo.Logger;
import io.demo.model.TokenUsage;
import io.demo.model.db.service.TokenUsageDBService;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

/**
 * Collects the token usage of the LLM providers and stores it in table
 * {@code tokenusage}. A daemon thread runs every
 * {@code tokenusage.interval.hours}; for each provider it resumes from the last
 * stored period (or {@code tokenusage.start.date}) and collects the completed
 * UTC days up to today. Days are always UTC (as in the vendors' APIs), so a
 * change of {@code server.zoneid} does not affect the stored data.
 */
@Service
public class TokenUsageService extends BaseService {

	static private Logger logger = Logger.getLogger(TokenUsageService.class.getName());

	private final TokenUsageDBService tokenUsageDBService;
	private final List<TokenUsageProvider> providers;

	private final Object lock = new Object();
	private volatile boolean running = false;
	private Thread workerThread;

	public TokenUsageService(Settings settings, TokenUsageDBService tokenUsageDBService, List<TokenUsageProvider> providers) {
		super(settings);
		this.tokenUsageDBService = tokenUsageDBService;
		this.providers = providers;
	}

	@PostConstruct
	protected void start() {
		if (!getSettings().isTokenUsageEnabled()) {
			logger.info("TokenUsageService disabled (tokenusage.enabled=false)");
			return;
		}
		running = true;
		workerThread = new Thread(this::run, "tokenusage-worker");
		workerThread.setDaemon(true);
		workerThread.start();
		logger.info("TokenUsageService worker thread started");
	}

	@PreDestroy
	protected void stop() {
		running = false;
		synchronized (lock) {
			lock.notifyAll();
		}
		if (workerThread != null)
			workerThread.interrupt();
	}

	/** wakes the worker to collect now */
	public void collectNow() {
		synchronized (lock) {
			lock.notifyAll();
		}
	}

	private void run() {
		while (running) {
			try {
				collectAll();
			} catch (Exception e) {
				logger.error(e, "Error collecting token usage");
			}
			try {
				synchronized (lock) {
					if (running)
						lock.wait(TimeUnit.HOURS.toMillis(getSettings().getTokenUsageIntervalHours()));
				}
			} catch (InterruptedException e) {
				break;
			}
		}
	}

	/** one pass over all the providers; a failing provider does not stop the others */
	public void collectAll() {

		OffsetDateTime startDate = getSettings().getTokenUsageStartDate().atStartOfDay().atOffset(ZoneOffset.UTC);
		OffsetDateTime today = OffsetDateTime.now(ZoneOffset.UTC).toLocalDate().atStartOfDay().atOffset(ZoneOffset.UTC);

		for (TokenUsageProvider p : providers) {

			if (!running)
				return;
			if (!p.isEnabled())
				continue;

			try {
				Optional<OffsetDateTime> last = tokenUsageDBService.getLastCollectedTo(p.getProviderId());
				OffsetDateTime from = startDate;
				if (last.isPresent() && last.get().isAfter(startDate))
					// the last stored day is collected again (it may have been incomplete)
					from = last.get().withOffsetSameInstant(ZoneOffset.UTC).minusDays(1);

				if (from.isAfter(today) || from.isEqual(today))
					continue;

				// do not request more than 30 days per call
				OffsetDateTime cursor = from;
				while (cursor.isBefore(today) && running) {
					OffsetDateTime end = cursor.plusDays(30).isBefore(today) ? cursor.plusDays(30) : today;
					List<TokenUsage> rows = p.collect(cursor, end);
					for (TokenUsage u : rows)
						tokenUsageDBService.upsert(u);
					logger.info("Token usage " + p.getProviderId() + " " + cursor.toLocalDate() + " -> " + end.toLocalDate() + ": " + rows.size() + " rows");
					cursor = end;
				}

			} catch (Exception e) {
				logger.error(e, "Token usage collection failed for provider " + p.getProviderId());
			}
		}
	}
}
