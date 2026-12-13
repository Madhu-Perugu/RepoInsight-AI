package com.repoinsight.webhook;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for GitHub webhook signature verification.
 */
@ConfigurationProperties(prefix = "github.webhook")
public record WebhookProperties(String secret) {
}
