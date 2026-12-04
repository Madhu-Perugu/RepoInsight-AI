package com.repoinsight.ai;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for analyzing a specific file in a GitHub repository.
 */
public record CodeAnalysisRequest(
        @NotBlank(message = "File path is required")
        String path,
        String ref,
        String question
) {
}
