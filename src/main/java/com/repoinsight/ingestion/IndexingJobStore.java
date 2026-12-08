package com.repoinsight.ingestion;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Component;

/**
 * Thread-safe in-memory store for tracking asynchronous indexing jobs.
 */
@Component
public class IndexingJobStore {

    private final ConcurrentHashMap<String, IndexingJob> jobs = new ConcurrentHashMap<>();

    public IndexingJob save(IndexingJob job) {
        jobs.put(job.jobId(), job);
        return job;
    }

    public Optional<IndexingJob> findById(String jobId) {
        return Optional.ofNullable(jobs.get(jobId));
    }

    public List<IndexingJob> findAll() {
        return jobs.values().stream()
                .sorted(Comparator.comparing(IndexingJob::createdAt).reversed())
                .toList();
    }

    public IndexingJob markRunning(String jobId) {
        return jobs.computeIfPresent(jobId, (id, current) -> new IndexingJob(
                current.jobId(),
                current.repository(),
                current.branch(),
                IndexingJobStatus.RUNNING,
                null,
                null,
                current.createdAt(),
                Instant.now(),
                null
        ));
    }

    public IndexingJob markCompleted(String jobId, IndexingResult result) {
        Instant now = Instant.now();
        return jobs.computeIfPresent(jobId, (id, current) -> new IndexingJob(
                current.jobId(),
                current.repository(),
                result.branch(),
                IndexingJobStatus.COMPLETED,
                result,
                null,
                current.createdAt(),
                now,
                now
        ));
    }

    public IndexingJob markFailed(String jobId, String errorMessage) {
        Instant now = Instant.now();
        return jobs.computeIfPresent(jobId, (id, current) -> new IndexingJob(
                current.jobId(),
                current.repository(),
                current.branch(),
                IndexingJobStatus.FAILED,
                null,
                errorMessage,
                current.createdAt(),
                now,
                now
        ));
    }
}
