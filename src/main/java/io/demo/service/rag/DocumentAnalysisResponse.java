package io.demo.service.rag;

/**
 * Mirrors the {@code DocumentAnalysisResponse} record returned by the Kbee RAG
 * Server ({@code /api/rag/document-analysis}).
 */
public record DocumentAnalysisResponse(
        String documentId,
        String documentTitle,
        String answer,
        String llm,
        String model) {

	/** the server does not return the llm yet: the client fills it ad hoc */
	public DocumentAnalysisResponse withLlm(String llm, String model) {
		return new DocumentAnalysisResponse(documentId, documentTitle, answer, llm, model);
	}
}
