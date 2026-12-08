package com.repoinsight.ingestion;

/**
 * Exception thrown when an indexing job ID cannot be found.
 */
public class IndexingJobNotFoundException extends RuntimeException {

    public IndexingJobNotFoundException(String jobId) {
        super("Indexing job '" + jobId + "' was not found.");
    }
}
