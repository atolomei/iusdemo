package io.demo.service.rag;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;


@JsonInclude(JsonInclude.Include.NON_NULL)
public record RagResponse(
        String queryId,
        String parentId,
        String question,
        String answer,
        List<Source> sources,
        Boolean exploreMoreResults
) {

    public RagResponse(
            String question,
            String answer,
            List<Source> sources) {

        this(null, null, question, answer, sources, null);
    }

    public RagResponse(
            String parentQueryId,
            String question,
            String answer,
            List<Source> sources) {

        this(null, parentQueryId, question, answer, sources, null);
    }

    public RagResponse withQueryId(String queryId) {

        return new RagResponse(
                queryId,
                parentId,
                question,
                answer,
                sources,
                exploreMoreResults
        );
    }

    public RagResponse withFollowUp(
            String queryId,
            String parentId) {

        return new RagResponse(
                queryId,
                parentId,
                question,
                answer,
                sources,
                exploreMoreResults
        );
    }

    public RagResponse withExploreMoreResults(boolean value) {

        return new RagResponse(
                queryId,
                parentId,
                question,
                answer,
                sources,
                value
        );
    }
    
    public List<Source> getSources() {
		return sources;
	}

	public String queryId() {
		return queryId;
	}
    
}