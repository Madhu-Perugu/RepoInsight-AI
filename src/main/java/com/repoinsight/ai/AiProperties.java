package com.repoinsight.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration properties for the OpenAI-compatible OmniRoute / Gemini gateway.
 */
@ConfigurationProperties(prefix = "ai.omniroute")
public record AiProperties(
        String baseUrl,
        String apiKey,
        String model,
        String embeddingModel
) {
}
