package com.repoinsight.ingestion;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * Coordinates asynchronous repository indexing jobs and job status queries.
 */
@Service
public class AsyncIndexingService {

    private final IndexingJobStore jobStore;
    private final AsyncIndexingWorker worker;

    public AsyncIndexingService(IndexingJobStore jobStore, AsyncIndexingWorker worker) {
        this.jobStore = jobStore;
        this.worker = worker;
    }

    public IndexingJob startIndexing(String owner, String repo, IndexingRequest request) {
        String jobId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        String branch = request != null ? request.branch() : null;

        IndexingJob queued = new IndexingJob(
                jobId,
                owner + "/" + repo,
                branch,
                IndexingJobStatus.QUEUED,
                null,
                null,
                now,
                now,
                null
        );

        jobStore.save(queued);
        worker.execute(jobId, owner, repo, request);
        return queued;
    }

    public IndexingJob getJob(String jobId) {
        return jobStore.findById(jobId)
                .orElseThrow(() -> new IndexingJobNotFoundException(jobId));
    }

    public List<IndexingJob> listJobs() {
        return jobStore.findAll();
    }
}
