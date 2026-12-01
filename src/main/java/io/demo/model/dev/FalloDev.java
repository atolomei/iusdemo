package io.demo.model.dev;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonProperty;

import io.demo.model.JsonObject;
import io.demo.model.LegalStance;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;


@Getter
@Setter
@NoArgsConstructor
public class FalloDev extends JsonObject implements Serializable {

	private static final long serialVersionUID = 1L;

	@JsonProperty("id")
	private String id;

	@JsonProperty("title")
	private String title;

	@JsonProperty("subtitle")
	private String subtitle;
	
	@JsonProperty("text")
	private String text;
	
	@JsonProperty("resumen")
	private String resumen;
	
	@JsonProperty("sumarios")
	private List<String> sumarios;

	@JsonProperty("referencias")
	private List<String> referencias;

	@JsonProperty("metadata")
	private Map<String, String> metadata;

	
	public Map<String, String> getMetadata() {
		return metadata;
	}
	
}
