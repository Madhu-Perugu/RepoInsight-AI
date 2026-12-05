package com.repoinsight.ingestion;

/**
 * Optional configuration for indexing a GitHub repository.
 */
public record IndexingRequest(
        String branch,
        Integer maxFiles,
        Boolean generateEmbeddings
) {
    public static final int DEFAULT_MAX_FILES = 50;

    public int effectiveMaxFiles() {
        return (maxFiles != null && maxFiles > 0) ? maxFiles : DEFAULT_MAX_FILES;
    }

    public boolean shouldGenerateEmbeddings() {
        return generateEmbeddings == null || generateEmbeddings;
    }
}
