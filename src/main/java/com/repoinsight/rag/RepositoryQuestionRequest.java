package com.repoinsight.rag;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for asking an architecture or code question about an indexed repository.
 */
public record RepositoryQuestionRequest(
        @NotBlank(message = "Question is required")
        String question,
        Integer topK,
        String branch
) {
    public static final int DEFAULT_TOP_K = 5;
    public static final int MAX_TOP_K = 20;

    public RepositoryQuestionRequest(String question, Integer topK) {
        this(question, topK, null);
    }

    public int effectiveTopK() {
        if (topK == null || topK <= 0) {
            return DEFAULT_TOP_K;
        }
        return Math.min(topK, MAX_TOP_K);
    }
}
