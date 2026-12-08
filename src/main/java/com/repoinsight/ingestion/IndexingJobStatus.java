package com.repoinsight.ingestion;

/**
 * Lifecycle state of an asynchronous repository indexing job.
 */
public enum IndexingJobStatus {
    QUEUED,
    RUNNING,
    COMPLETED,
    FAILED
}
