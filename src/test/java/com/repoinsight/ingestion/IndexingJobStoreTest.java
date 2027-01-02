package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class IndexingJobStoreTest {

    @Autowired
    private IndexingJobStore jobStore;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void cleanTable() {
        jdbcClient.sql("DELETE FROM indexing_jobs").update();
    }

    @Test
    void persistsFullSuccessLifecycle() {
        Instant now = Instant.now();
        IndexingJob queued = new IndexingJob(
                "job-100", "octocat/Hello-World", "main",
                IndexingJobStatus.QUEUED, null, null, now, now, null
        );

        jobStore.save(queued);
        assertThat(jobStore.findById("job-100")).isPresent();

        IndexingJob running = jobStore.markRunning("job-100");
        assertThat(running.status()).isEqualTo(IndexingJobStatus.RUNNING);

        IndexingResult result = new IndexingResult("octocat/Hello-World", "main", 3, 7, true, Instant.now());
        IndexingJob completed = jobStore.markCompleted("job-100", result);

        assertThat(completed.status()).isEqualTo(IndexingJobStatus.COMPLETED);
        assertThat(completed.result()).isNotNull();
        assertThat(completed.result().filesProcessed()).isEqualTo(3);
        assertThat(completed.result().chunksStored()).isEqualTo(7);
        assertThat(completed.completedAt()).isNotNull();
    }

    @Test
    void persistsFailureAndListsJobs() {
        Instant now = Instant.now();
        jobStore.save(new IndexingJob(
                "job-200", "spring-projects/spring-boot", "main",
                IndexingJobStatus.QUEUED, null, null, now, now, null
        ));

        IndexingJob failed = jobStore.markFailed("job-200", "Upstream timeout");

        assertThat(failed.status()).isEqualTo(IndexingJobStatus.FAILED);
        assertThat(failed.errorMessage()).isEqualTo("Upstream timeout");

        List<IndexingJob> all = jobStore.findAll();
        assertThat(all).hasSize(1);
        assertThat(all.getFirst().jobId()).isEqualTo("job-200");
    }

    @Test
    void deleteOlderThanRemovesOnlyExpiredCompletedOrFailedJobs() {
        Instant old = Instant.now().minus(40, ChronoUnit.DAYS);
        Instant recent = Instant.now();

        jobStore.save(new IndexingJob(
                "job-old-done", "octocat/Hello-World", "main",
                IndexingJobStatus.COMPLETED, null, null, old, old, old
        ));
        jobStore.save(new IndexingJob(
                "job-old-running", "octocat/Hello-World", "main",
                IndexingJobStatus.RUNNING, null, null, old, old, null
        ));
        jobStore.save(new IndexingJob(
                "job-new-done", "octocat/Hello-World", "main",
                IndexingJobStatus.COMPLETED, null, null, recent, recent, recent
        ));

        int deleted = jobStore.deleteOlderThan(Instant.now().minus(30, ChronoUnit.DAYS));

        assertThat(deleted).isEqualTo(1);
        assertThat(jobStore.findById("job-old-done")).isEmpty();
        assertThat(jobStore.findById("job-old-running")).isPresent();
        assertThat(jobStore.findById("job-new-done")).isPresent();
    }
}
