package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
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
}
