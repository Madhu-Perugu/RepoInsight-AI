package com.repoinsight.history;

import java.time.Instant;

/**
 * Persisted record of an AI analysis, audit, PR review, or RAG Q&A output.
 */
public record AnalysisHistoryEntry(
        Long id,
        String kind,
        String repository,
        String target,
        String model,
        String promptSummary,
        String output,
        Instant createdAt
) {
}
