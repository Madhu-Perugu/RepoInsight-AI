package com.repoinsight.ingestion;

import java.time.Instant;

/**
 * Summary of a completed repository indexing run.
 */
public record IndexingResult(
        String repository,
        String branch,
        int filesProcessed,
        int chunksStored,
        boolean embeddingsGenerated,
        Instant indexedAt
) {
}
