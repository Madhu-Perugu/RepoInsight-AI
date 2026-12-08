package com.repoinsight.ingestion;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Executes repository indexing jobs asynchronously on Spring's task executor.
 */
@Component
public class AsyncIndexingWorker {

    private static final Logger log = LoggerFactory.getLogger(AsyncIndexingWorker.class);

    private final RepositoryIndexingService indexingService;
    private final IndexingJobStore jobStore;

    public AsyncIndexingWorker(RepositoryIndexingService indexingService, IndexingJobStore jobStore) {
        this.indexingService = indexingService;
        this.jobStore = jobStore;
    }

    @Async
    public void execute(String jobId, String owner, String repo, IndexingRequest request) {
        jobStore.markRunning(jobId);
        try {
            IndexingResult result = indexingService.indexRepository(owner, repo, request);
            jobStore.markCompleted(jobId, result);
        } catch (Exception ex) {
            log.warn("Async indexing job {} failed for {}/{}: {}", jobId, owner, repo, ex.getMessage());
            jobStore.markFailed(jobId, ex.getMessage());
        }
    }
}
