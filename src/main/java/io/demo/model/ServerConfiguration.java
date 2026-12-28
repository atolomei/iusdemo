package io.demo.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Server configuration (single row): name, tagline and the Analytics / Matomo
 * snippets rendered in the head of every page.
 */
@JsonInclude(Include.NON_NULL)
@Entity
@Table(name = "serverconfig")
@Getter
@Setter
@NoArgsConstructor
public class ServerConfiguration extends DemoDBObject {

	@Column(name = "tagline", length = 256)
	private String tagline;

	@Column(name = "analytics", columnDefinition = "text")
	private String analytics;

	@Column(name = "matomo", columnDefinition = "text")
	private String matomo;
	
	@Column(name = "organization", columnDefinition = "text")
	private String organization;

	@Column(name = "reasoningEffortDefault", length = 32)
	private String reasoningEffortDefault = "medium";
	
	@Column(name = "llmDefault", length = 256)
	private String llmDefault = "qwen";
	
	@Column(name = "defaultPassword", length = 256)
	private String defaultPassword;
	
	@Column(name = "dateRangeDefault", length = 32)
	private String dateRangeDefault = "10y";
	
	@Column(name = "searchTypeDefault", length = 32)
	private String searchTypeDefault = "lexical";
	
	@Column(name = "discussionGroupsEnabled")
	private Boolean discussionGroupsEnabled = Boolean.FALSE;
	
	// general users
	@Column(name = "useExternalUrl")
	private Boolean useExternalUrl = Boolean.FALSE;
	@Column(name = "showResumen")
	private Boolean showResumen = Boolean.FALSE;
	@Column(name = "showInformacion")
	private Boolean showInformacion = Boolean.FALSE;
	@Column(name = "showVotoDisidencia")
	private Boolean showVotoDisidencia = Boolean.FALSE;
	@Column(name = "showReferencias")
	private Boolean showReferencias = Boolean.FALSE;
	@Column(name = "showSumarios")
	private Boolean showSumarios = Boolean.FALSE;
	@Column(name = "showSumariosPJSF")
	private Boolean showSumariosPJSF = Boolean.FALSE;

	// admin / root
	@Column(name = "adminUseExternalUrl")
	private Boolean adminUseExternalUrl = Boolean.TRUE;
	@Column(name = "adminShowResumen")
	private Boolean adminShowResumen = Boolean.TRUE;
	@Column(name = "adminShowInformacion")
	private Boolean adminShowInformacion = Boolean.TRUE;
	@Column(name = "adminShowVotoDisidencia")
	private Boolean adminShowVotoDisidencia = Boolean.TRUE;
	@Column(name = "adminShowReferencias")
	private Boolean adminShowReferencias = Boolean.TRUE;
	@Column(name = "adminShowSumarios")
	private Boolean adminShowSumarios = Boolean.TRUE;
	@Column(name = "adminShowSumariosPJSF")
	private Boolean adminShowSumariosPJSF = Boolean.TRUE;


public String getAppName() {
		return getName();
	}

	public void setAppName(String name) {
		setAppName(name);
	}
}
