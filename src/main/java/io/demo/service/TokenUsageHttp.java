package io.demo.service;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Minimal JSON GET helper for the token usage providers. */
final class TokenUsageHttp {

	private static final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();
	private static final ObjectMapper mapper = new ObjectMapper();

	private TokenUsageHttp() {
	}

	static JsonNode get(String url, Map<String, String> params, String bearerKey) throws IOException, InterruptedException {

		StringBuilder sb = new StringBuilder(url);
		char sep = url.contains("?") ? '&' : '?';
		for (Map.Entry<String, String> e : params.entrySet()) {
			// keys ending in "[]" carry a comma-separated list: one repeated parameter per value
			if (e.getKey().endsWith("[]")) {
				for (String v : e.getValue().split(",")) {
					if (v.isBlank())
						continue;
					sb.append(sep).append(e.getKey()).append('=').append(URLEncoder.encode(v.trim(), StandardCharsets.UTF_8));
					sep = '&';
				}
				continue;
			}
			sb.append(sep).append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue(), StandardCharsets.UTF_8));
			sep = '&';
		}

		HttpRequest req = HttpRequest.newBuilder(URI.create(sb.toString())).timeout(Duration.ofSeconds(60)).header("Authorization", "Bearer " + bearerKey).header("Accept", "application/json").GET().build();
		HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

		if (res.statusCode() / 100 != 2)
			throw new IOException("HTTP " + res.statusCode() + " " + url + " -> " + res.body());

		return mapper.readTree(res.body());
	}

	/** POST with a JSON body */
	static JsonNode postJson(String url, String jsonBody, String bearerKey) throws IOException, InterruptedException {

		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(60)).header("Authorization", "Bearer " + bearerKey).header("Content-Type", "application/json")
				.header("Accept", "application/json").POST(HttpRequest.BodyPublishers.ofString(jsonBody)).build();
		HttpResponse<String> res = client.send(req, HttpResponse.BodyHandlers.ofString());

		if (res.statusCode() / 100 != 2)
			throw new IOException("HTTP " + res.statusCode() + " " + url + " -> " + res.body());

		return mapper.readTree(res.body());
	}
}
