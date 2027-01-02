package com.repoinsight.ingestion;

import java.time.Instant;

/**
 * Summary of a completed repository indexing run.
 */
public record IndexingResult(
        String repository,
        String branch,
        int filesProcessed,
        int filesSkipped,
        int chunksStored,
        boolean embeddingsGenerated,
        Instant indexedAt
) {
    public IndexingResult(
            String repository,
            String branch,
            int filesProcessed,
            int chunksStored,
            boolean embeddingsGenerated,
            Instant indexedAt
    ) {
        this(repository, branch, filesProcessed, 0, chunksStored, embeddingsGenerated, indexedAt);
    }
}
