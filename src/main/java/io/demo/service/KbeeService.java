package io.demo.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import io.demo.Logger;
import io.demo.judicial.Juez;
import kbee.api.model.ApiFacet;
import kbee.api.model.ApiMember;
import kbee.api.model.ApiResponse;
import kbee.api.model.ApiSearch;
import kbee.api.model.ApiSearchResult;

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
	private final ObjectMapper searchMapper = new ObjectMapper().setSerializationInclusion(JsonInclude.Include.NON_NULL).configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false).addMixIn(ApiFacet.class, NoTypeInfoMixIn.class)
			.addMixIn(ApiMember.class, NoTypeInfoMixIn.class);

	/**
	 * The server does not send the {@code type} property on facets and facet
	 * members, so the polymorphic type resolution inherited from
	 * {@code ApiObject} is disabled for them (plain bean deserialization).
	 */
	@JsonTypeInfo(use = JsonTypeInfo.Id.NONE)
	private static abstract class NoTypeInfoMixIn {
	}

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

	
	
	/**
	 * Retrieves all the members of the {@code juez} DataSet
	 * ({@code GET {url}/{application}/datasets/juez/values}), following the
	 * pagination of the server.
	 *
	 * @return the judges, or null if the server could not be reached
	 */
	public java.util.List<io.demo.model.catalog.Juez> getJueces() {
		java.util.List<JsonNode> members = getDataSetMembers(io.demo.model.catalog.Juez.DataSetAlias);
		if (members == null)
			return null;
		java.util.List<io.demo.model.catalog.Juez> list = new java.util.ArrayList<>();
		for (JsonNode n : members) {
			io.demo.model.catalog.Juez j = toJuez(n);
			if (j != null)
				list.add(j);
		}
		return list;
	}

	/**
	 * Retrieves all the members of the {@code tipodocumento} DataSet. The label of
	 * each one is its KBEE value.
	 *
	 * @return the document types, or null if the server could not be reached
	 */
	public java.util.List<io.demo.model.catalog.TipoDocumento> getTiposDocumento() {
		java.util.List<JsonNode> members = getDataSetMembers(io.demo.model.catalog.TipoDocumento.DataSetAlias);
		if (members == null)
			return null;
		java.util.List<io.demo.model.catalog.TipoDocumento> list = new java.util.ArrayList<>();
		for (JsonNode n : members) {
			String value = n.path("value").asText(n.path("displayName").asText("")).trim();
			if (!value.isEmpty())
				list.add(new io.demo.model.catalog.TipoDocumento(n.path("id").asText(), value, value));
		}
		return list;
	}

	/**
	 * Members (json) of a DataSet
	 * ({@code GET {url}/{application}/datasets/{alias}/values}), following the
	 * pagination of the server.
	 *
	 * @return the members, or null if the server could not be reached
	 */
	private java.util.List<JsonNode> getDataSetMembers(String alias) {
		try {
			Settings s = getSettings();
			String base = s.getKbeeApiUrl().replaceAll("/+$", "") + "/" + s.getKbeeApiApplication() + "/datasets/" + alias + "/values";

			java.util.Map<String, JsonNode> result = new java.util.LinkedHashMap<>();
			int offset = 0;
			int pageSize = 200;
			String firstIdPrev = null;

			while (true) {
				String json = get(URI.create(base + "?offset=" + offset + "&pageSize=" + pageSize));
				if (json == null)
					return result.isEmpty() ? null : new java.util.ArrayList<>(result.values());

				JsonNode root = om.readTree(json);
				JsonNode page = root.path("page");
				if (!page.isArray() || page.size() == 0)
					break;

				String firstId = page.get(0).path("id").asText(null);
				if (firstId != null && firstId.equals(firstIdPrev))
					break; // the server ignored the offset
				firstIdPrev = firstId;

				for (JsonNode n : page) {
					String id = n.path("id").asText("");
					if (!id.isBlank())
						result.put(id, n);
				}

				offset += page.size();
				int total = root.path("size").asInt(0);
				if (offset >= total)
					break;
			}
			return new java.util.ArrayList<>(result.values());

		} catch (Exception e) {
			logger.error(e, "Error retrieving KBEE dataset -> " + alias);
			return null;
		}
	}

	private io.demo.model.catalog.Juez toJuez(JsonNode n) {
		String id = n.path("id").asText(null);
		if (id == null || id.isBlank())
			return null;

		String nombre = attribute(n, "Nombre");
		String apellido = attribute(n, "Apellido");
		String value = n.path("value").asText(null);

		if (value == null || value.isBlank())
			value = ((nombre != null ? nombre : "") + ", " + (apellido != null ? apellido : "")).trim();

		return new io.demo.model.catalog.Juez(id, value, nombre, apellido);
	}

	/** first value of the attribute with the given name */
	private String attribute(JsonNode value, String name) {
		for (JsonNode a : value.path("attributes"))
			if (name.equalsIgnoreCase(a.path("attribute").path("name").asText())) {
				JsonNode values = a.path("values");
				if (values.isArray() && values.size() > 0)
					return values.get(0).path("value").asText(null);
			}
		return null;
	}

	/**
	 * Executes a lexical search ({@code POST {url}/{domain}/files}, where the
	 * domain is the {@code site} of the search, e.g. "pjsf"). The raw JSON of the
	 * response is logged at debug level.
	 *
	 * @return the response, or null if the server could not be reached / error
	 */
	public ApiResponse<ApiSearchResult> lexicalSearch(ApiSearch query) {
		try {
			Settings s = getSettings();
			String domain = (query.getSite() != null && !query.getSite().isBlank()) ? query.getSite() : "pjsf";
			String base = s.getKbeeApiUrl().replaceAll("/+$", "");
			URI uri = URI.create(base + "/" + domain + "/files");

			String body = searchMapper.writeValueAsString(query);
		
			
			//body= "{\"filters\":{\"text\":\"probation\",\"fecha\":\"2016-12-24 TO *\",\"juez\":[\"199713\"]},\"site\":\"pjsf\",\"facets\":true,\"page\":0,\"pageSize\":20,\"sort\":\"relevance\"}";
			
			logger.debug("lexical search -> " + uri + " " + body);

		
			
			String credentials = Base64.getEncoder().encodeToString((s.getKbeeApiUser() + ":" + s.getKbeeApiPassword()).getBytes(StandardCharsets.UTF_8));

			HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(60)).header("Authorization", "Basic " + credentials).header("Accept", "application/json").header("Content-Type", "application/json")
					.POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8)).build();

			HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

			if (response.statusCode() != 200) {
				logger.warn("KBEE server returned " + response.statusCode() + " for lexical search -> " + uri);
				return null;
			}

			// logger.debug("lexical search response -> " + response.body());

			ApiResponse<ApiSearchResult> res = searchMapper.readValue(response.body(), new TypeReference<ApiResponse<ApiSearchResult>>() {
			});
 
			
			logger.debug("Size->" + res.getSize());
		
			// logger.debug(" facets ->" + res.getFacets().toString());
			
			
			
			return res;
					
		} catch (Exception e) {
			logger.error(e, "Error executing KBEE lexical search");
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
