package com.repoinsight.common;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Per-client fixed-window rate limiting configuration under {@code app.rate-limit.*}.
 */
@ConfigurationProperties(prefix = "app.rate-limit")
public record RateLimitProperties(
        boolean enabled,
        int requestsPerMinute
) {
    public int effectiveRequestsPerMinute() {
        return requestsPerMinute > 0 ? requestsPerMinute : 60;
    }
}
