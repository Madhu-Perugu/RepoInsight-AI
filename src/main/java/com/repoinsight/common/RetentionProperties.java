package com.repoinsight.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Retention policy configuration for scheduled cleanup of old jobs and analysis history.
 */
@ConfigurationProperties(prefix = "app.retention")
public record RetentionProperties(
        boolean enabled,
        int jobRetentionDays,
        int historyRetentionDays
) {
    public int effectiveJobRetentionDays() {
        return jobRetentionDays > 0 ? jobRetentionDays : 30;
    }

    public int effectiveHistoryRetentionDays() {
        return historyRetentionDays > 0 ? historyRetentionDays : 30;
    }
}
