package com.repoinsight.rag;

import java.util.List;

/**
 * RAG response containing the AI-generated answer and the retrieved code chunk citations.
 */
public record RepositoryQuestionResponse(
        String repository,
        String question,
        String model,
        String answer,
        List<CodeReference> references
) {
}
