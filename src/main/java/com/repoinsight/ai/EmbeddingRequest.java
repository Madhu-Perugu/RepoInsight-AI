package com.repoinsight.ai;

/**
 * OpenAI-compatible embedding request payload sent to OmniRoute / Gemini.
 */
public record EmbeddingRequest(
        String model,
        String input
) {
}
