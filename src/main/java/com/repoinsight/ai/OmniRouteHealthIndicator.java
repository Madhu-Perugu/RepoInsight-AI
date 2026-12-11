package com.repoinsight.ai;

import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.stereotype.Component;

/**
 * Exposes the configured OmniRoute / Gemini gateway metadata in {@code /actuator/health}.
 */
@Component("omniroute")
public class OmniRouteHealthIndicator implements HealthIndicator {

    private final AiProperties properties;

    public OmniRouteHealthIndicator(AiProperties properties) {
        this.properties = properties;
    }

    @Override
    public Health health() {
        return Health.up()
                .withDetail("baseUrl", nonNull(properties.baseUrl()))
                .withDetail("model", nonNull(properties.model()))
                .withDetail("embeddingModel", nonNull(properties.embeddingModel()))
                .build();
    }

    private static String nonNull(String value) {
        return value != null ? value : "";
    }
}
