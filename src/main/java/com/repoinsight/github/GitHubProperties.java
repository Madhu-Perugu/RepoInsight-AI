package com.repoinsight.github;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Typed configuration properties for the GitHub REST API client.
 */
@ConfigurationProperties(prefix = "github.api")
public record GitHubProperties(
        String baseUrl,
        String token
) {
}
