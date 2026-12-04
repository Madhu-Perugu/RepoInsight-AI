package com.repoinsight.ai;

/**
 * Response payload containing the AI-generated code analysis for a repository file.
 */
public record CodeAnalysisResponse(
        String repository,
        String path,
        String ref,
        String model,
        String question,
        String analysis
) {
}
