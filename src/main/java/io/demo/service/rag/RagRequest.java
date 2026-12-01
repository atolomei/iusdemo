package io.demo.service.rag;

import java.util.Map;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonInclude.Include;

/**
 * Mirror of {@code kbee.rag.search.RagRequest} from the Kbee RAG Server.
 * <p>
 * {@code userId} is optional and is omitted from the JSON when null, so the
 * request stays compatible with servers that do not support it yet.
 * </p>
 */
public record RagRequest(
        String question,
        Map<String, String> parameters,
        Integer topK,
        String llm,
        String reasoningEffort,
        @JsonInclude(Include.NON_NULL) String userId) {

    public RagRequest(String question, Map<String, String> parameters, Integer topK, String llm, String reasoningEffort) {
        this(question, parameters, topK, llm, reasoningEffort, null);
    }
}