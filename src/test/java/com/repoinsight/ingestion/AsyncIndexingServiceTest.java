package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AsyncIndexingServiceTest {

    @Mock
    private IndexingJobStore jobStore;

    @Mock
    private AsyncIndexingWorker worker;

    @Mock
    private RepositoryIndexingService indexingService;

    @InjectMocks
    private AsyncIndexingService asyncService;

    @Test
    void startIndexingQueuesJobAndDispatchesWorker() {
        IndexingJob job = asyncService.startIndexing("octocat", "Hello-World", new IndexingRequest("main", 10, true));

        assertThat(job.jobId()).isNotBlank();
        assertThat(job.status()).isEqualTo(IndexingJobStatus.QUEUED);
        assertThat(job.repository()).isEqualTo("octocat/Hello-World");
        verify(jobStore).save(any(IndexingJob.class));
        verify(worker).execute(eq(job.jobId()), eq("octocat"), eq("Hello-World"), any());
    }

    @Test
    void workerMarksJobCompletedOnSuccess() {
        IndexingResult result = new IndexingResult("octocat/Hello-World", "main", 2, 4, true, Instant.now());
        when(indexingService.indexRepository("octocat", "Hello-World", null)).thenReturn(result);

        AsyncIndexingWorker realWorker = new AsyncIndexingWorker(indexingService, jobStore);
        realWorker.execute("job-1", "octocat", "Hello-World", null);

        verify(jobStore).markRunning("job-1");
        verify(jobStore).markCompleted("job-1", result);
    }

    @Test
    void workerMarksJobFailedOnException() {
        when(indexingService.indexRepository("octocat", "Hello-World", null))
                .thenThrow(new RuntimeException("GitHub rate limit exceeded"));

        AsyncIndexingWorker realWorker = new AsyncIndexingWorker(indexingService, jobStore);
        realWorker.execute("job-2", "octocat", "Hello-World", null);

        verify(jobStore).markRunning("job-2");
        verify(jobStore).markFailed("job-2", "GitHub rate limit exceeded");
    }

    @Test
    void getJobThrowsWhenNotFound() {
        when(jobStore.findById("missing-id")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> asyncService.getJob("missing-id"))
                .isInstanceOf(IndexingJobNotFoundException.class);
    }
}
