package io.demo.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.demo.Logger;

/**
 * Retrieves documents from the KBEE server REST API
 * ({@code GET {url}/file/{application}/{domain}/{externalId}}).
 * <p>
 * The KBEE SDK client ({@code KbeeApiService}) is not used because it was
 * compiled against an older Spring version and is binary incompatible with
 * Spring 7 ({@code HttpHeaders} no longer implements {@code MultiValueMap}).
 * The raw JSON of the {@code ApiFile} is retrieved instead.
 * </p>
 */
@Service
public class KbeeService extends BaseService {

	static private Logger logger = Logger.getLogger(KbeeService.class.getName());

	private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).followRedirects(HttpClient.Redirect.NORMAL).build();
	private final ObjectMapper om = new ObjectMapper();

	public KbeeService(Settings settings) {
		super(settings);
	}

	/**
	 * Retrieves the KBEE file (json) with the given external id (PJSF id for
	 * sentencias, e.g. "52783"; "52783-5" for sumarios). {@code seededAttributes}
	 * (duplicate of {@code attributes}) is dropped.
	 * 
	 * @return the json, or null if not found / error
	 */
	public String getFileJson(String externalId) {
		try {
			Settings s = getSettings();
			String user = s.getKbeeApiUser();
			int i = user.indexOf('@');
			if (i <= 0)
				throw new IllegalStateException("kbee.api.user must have the form user@domain");
			String domain = user.substring(i + 1);

			String base = s.getKbeeApiUrl().replaceAll("/+$", "");
			return get(URI.create(base + "/file/" + s.getKbeeApiApplication() + "/" + domain + "/" + externalId));
		} catch (Exception e) {
			logger.error(e, "Error retrieving KBEE file -> " + externalId);
			return null;
		}
	}

	/**
	 * Retrieves a KBEE file using the href returned by the server in a
	 * relationship (e.g. "file/51204/517082"), used for documents that have no
	 * externalId.
	 * 
	 * @return the json, or null if not found / error
	 */
	public String getFileJsonByHref(String href) {
		try {
			String base = getSettings().getKbeeApiUrl().replaceAll("/+$", "");
			return get(URI.create(base + "/" + href.replaceAll("^/+", "")));
		} catch (Exception e) {
			logger.error(e, "Error retrieving KBEE file -> " + href);
			return null;
		}
	}

	private String get(URI uri) {
		try {
			Settings s = getSettings();
			String user = s.getKbeeApiUser();

			String credentials = Base64.getEncoder().encodeToString((user + ":" + s.getKbeeApiPassword()).getBytes(StandardCharsets.UTF_8));

			HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(45)).header("Authorization", "Basic " + credentials).header("Accept", "application/json").GET().build();

			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

			if (response.statusCode() != 200) {
				logger.warn("KBEE server returned " + response.statusCode() + " for -> " + uri);
				return null;
			}

			JsonNode tree = om.readTree(response.body());
			if (tree instanceof ObjectNode)
				((ObjectNode) tree).remove("seededAttributes");
			return om.writeValueAsString(tree);

		} catch (Exception e) {
			logger.error(e, "Error retrieving KBEE file -> " + uri);
			return null;
		}
	}
}
