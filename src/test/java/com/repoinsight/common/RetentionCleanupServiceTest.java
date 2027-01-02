package com.repoinsight.common;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.history.AnalysisHistoryStore;
import com.repoinsight.ingestion.IndexingJobStore;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class RetentionCleanupServiceTest {

    @Test
    void skipsCleanupWhenDisabled() {
        IndexingJobStore jobStore = mock(IndexingJobStore.class);
        AnalysisHistoryStore historyStore = mock(AnalysisHistoryStore.class);

        RetentionCleanupService service = new RetentionCleanupService(
                new RetentionProperties(false, 30, 30), jobStore, historyStore
        );
        service.runCleanup();

        verify(jobStore, never()).deleteOlderThan(any());
        verify(historyStore, never()).deleteOlderThan(any());
    }

    @Test
    void prunesOldJobsAndHistoryWhenEnabled() {
        IndexingJobStore jobStore = mock(IndexingJobStore.class);
        AnalysisHistoryStore historyStore = mock(AnalysisHistoryStore.class);
        when(jobStore.deleteOlderThan(any(Instant.class))).thenReturn(2);
        when(historyStore.deleteOlderThan(any(Instant.class))).thenReturn(3);

        RetentionCleanupService service = new RetentionCleanupService(
                new RetentionProperties(true, 14, 7), jobStore, historyStore
        );
        service.runCleanup();

        verify(jobStore).deleteOlderThan(any(Instant.class));
        verify(historyStore).deleteOlderThan(any(Instant.class));
    }
}
