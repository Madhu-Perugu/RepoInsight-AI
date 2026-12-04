package com.repoinsight.health;

import java.time.Instant;

/**
 * Represents the health status payload returned by {@link HealthController}.
 */
public record HealthResponse(
        String status,
        String application,
        Instant timestamp
) {
}
