package io.demo.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.security.authentication.event.LogoutSuccessEvent;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;

import io.demo.Logger;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;

/**
 * Logs sign in / sign out events (logger "login") and the session duration of
 * each user. Sessions that expire without an explicit logout are also logged.
 */
@Component
public class SecurityAuditListener implements HttpSessionListener {

	private static final Logger logger = Logger.getLogger(SecurityAuditListener.class.getName());

	private static final Logger loginLogger = Logger.getLogger("login");

	/** username -> sign in time */
	private final Map<String, Instant> signins = new ConcurrentHashMap<>();

	@EventListener
	public void handleAuthenticationSuccess(AuthenticationSuccessEvent event) {
		Authentication auth = event.getAuthentication();
		if (auth == null)
			return;
		signins.put(auth.getName(), Instant.now());
		loginLogger.info("log in successful -> " + auth.getName());
	}

	@EventListener
	public void handleLogoutSuccess(LogoutSuccessEvent event) {
		Authentication auth = event.getAuthentication();
		if (auth == null) {
			loginLogger.info("log out successful -> null");
			return;
		}
		logSignout(auth.getName(), "log out");
	}

	/** session expired or invalidated without explicit logout */
	@Override
	public void sessionDestroyed(HttpSessionEvent se) {
		try {
			Object sc = se.getSession().getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
			if (sc instanceof SecurityContext c && c.getAuthentication() != null)
				logSignout(c.getAuthentication().getName(), "session expired");
		} catch (IllegalStateException e) {
			// session already invalidated
			logger.debug("session already invalidated");
		}
	}

	private void logSignout(String username, String reason) {
		Instant start = signins.remove(username);
		// null -> already logged (logout fires before the session is destroyed)
		if (start == null)
			return;
		Duration d = Duration.between(start, Instant.now());
		loginLogger.info(reason + " -> " + username + " | session duration: " + d.toMinutes() + " min " + (d.toSeconds() % 60) + " s");
	}
}
