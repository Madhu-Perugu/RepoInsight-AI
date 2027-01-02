package com.repoinsight.common;

import com.repoinsight.history.AnalysisHistoryStore;
import com.repoinsight.ingestion.IndexingJobStore;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Periodically prunes expired indexing jobs and analysis history records.
 */
@Service
public class RetentionCleanupService {

    private static final Logger log = LoggerFactory.getLogger(RetentionCleanupService.class);

    private final RetentionProperties properties;
    private final IndexingJobStore jobStore;
    private final AnalysisHistoryStore historyStore;

    public RetentionCleanupService(
            RetentionProperties properties,
            IndexingJobStore jobStore,
            AnalysisHistoryStore historyStore
    ) {
        this.properties = properties;
        this.jobStore = jobStore;
        this.historyStore = historyStore;
    }

    @Scheduled(cron = "${app.retention.cron:0 0 3 * * *}")
    public void runCleanup() {
        if (!properties.enabled()) {
            return;
        }
        Instant now = Instant.now();
        Instant jobCutoff = now.minus(properties.effectiveJobRetentionDays(), ChronoUnit.DAYS);
        Instant historyCutoff = now.minus(properties.effectiveHistoryRetentionDays(), ChronoUnit.DAYS);

        int deletedJobs = jobStore.deleteOlderThan(jobCutoff);
        int deletedHistory = historyStore.deleteOlderThan(historyCutoff);

        if (deletedJobs > 0 || deletedHistory > 0) {
            log.info("Retention cleanup removed {} indexing jobs and {} history entries", deletedJobs, deletedHistory);
        }
    }
}
