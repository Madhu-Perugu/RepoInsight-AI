package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AsyncIndexingServiceTest {

    @Mock
    private AsyncIndexingWorker worker;

    @Mock
    private RepositoryIndexingService indexingService;

    private IndexingJobStore jobStore;
    private AsyncIndexingService asyncService;

    @BeforeEach
    void setUp() {
        jobStore = new IndexingJobStore();
        asyncService = new AsyncIndexingService(jobStore, worker);
    }

    @Test
    void startIndexingQueuesJobAndDispatchesWorker() {
        IndexingJob job = asyncService.startIndexing("octocat", "Hello-World", new IndexingRequest("main", 10, true));

        assertThat(job.jobId()).isNotBlank();
        assertThat(job.status()).isEqualTo(IndexingJobStatus.QUEUED);
        assertThat(job.repository()).isEqualTo("octocat/Hello-World");
        assertThat(asyncService.getJob(job.jobId()).status()).isEqualTo(IndexingJobStatus.QUEUED);
        verify(worker).execute(eq(job.jobId()), eq("octocat"), eq("Hello-World"), any());
    }

    @Test
    void workerMarksJobCompletedOnSuccess() {
        IndexingJob job = asyncService.startIndexing("octocat", "Hello-World", null);
        IndexingResult result = new IndexingResult("octocat/Hello-World", "main", 2, 4, true, Instant.now());
        when(indexingService.indexRepository("octocat", "Hello-World", null)).thenReturn(result);

        AsyncIndexingWorker realWorker = new AsyncIndexingWorker(indexingService, jobStore);
        realWorker.execute(job.jobId(), "octocat", "Hello-World", null);

        IndexingJob completed = asyncService.getJob(job.jobId());
        assertThat(completed.status()).isEqualTo(IndexingJobStatus.COMPLETED);
        assertThat(completed.result()).isEqualTo(result);
        assertThat(completed.completedAt()).isNotNull();
    }

    @Test
    void workerMarksJobFailedOnException() {
        IndexingJob job = asyncService.startIndexing("octocat", "Hello-World", null);
        when(indexingService.indexRepository("octocat", "Hello-World", null))
                .thenThrow(new RuntimeException("GitHub rate limit exceeded"));

        AsyncIndexingWorker realWorker = new AsyncIndexingWorker(indexingService, jobStore);
        realWorker.execute(job.jobId(), "octocat", "Hello-World", null);

        IndexingJob failed = asyncService.getJob(job.jobId());
        assertThat(failed.status()).isEqualTo(IndexingJobStatus.FAILED);
        assertThat(failed.errorMessage()).isEqualTo("GitHub rate limit exceeded");
    }

    @Test
    void getJobThrowsWhenNotFound() {
        assertThatThrownBy(() -> asyncService.getJob("missing-id"))
                .isInstanceOf(IndexingJobNotFoundException.class);
    }
}
