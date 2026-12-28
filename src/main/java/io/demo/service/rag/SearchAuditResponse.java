package io.demo.service.rag;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;


/**
 * Mirror of {@code kbee.rag.audit.SearchAuditResponse} from the Kbee RAG Server
 * ({@code POST /api/audit/searches}).
 */
public record SearchAuditResponse(
		   UUID id,
	        String userId,
	        String llm,
	        OffsetDateTime startedAt,
	        OffsetDateTime finishedAt,
	        AuditStatus result,
	        String error,
	        String question,
	        Integer requestedTopK,
	        Map<String, Object> parameters,
	        EnhancedQuestion enhancedQuestion,
	        RagResponse response,
	        AuditTimings timings) {



public String toString() {
		return "SearchAuditResponse [id=" + id + ", userId=" + userId + ", llm=" + llm + ", startedAt=" + startedAt
				+ ", finishedAt=" + finishedAt + ", result=" + result + ", error=" + error + ", question=" + question
				+ ", requestedTopK=" + requestedTopK + ", parameters=" + parameters + ", enhancedQuestion="
				+ enhancedQuestion + ", response=" + response + ", timings=" + timings + "]";
	}

}
