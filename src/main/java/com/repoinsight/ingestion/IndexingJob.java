package com.repoinsight.ingestion;

import java.time.Instant;

/**
 * Snapshot of an asynchronous repository indexing job's state and result.
 */
public record IndexingJob(
        String jobId,
        String repository,
        String branch,
        IndexingJobStatus status,
        IndexingResult result,
        String errorMessage,
        Instant createdAt,
        Instant updatedAt,
        Instant completedAt
) {
}
