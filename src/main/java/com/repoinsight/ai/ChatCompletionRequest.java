package com.repoinsight.ai;

import java.util.List;

/**
 * OpenAI-compatible chat completion request payload sent to OmniRoute / Gemini.
 */
public record ChatCompletionRequest(
        String model,
        List<Message> messages
) {
    public record Message(String role, String content) {
    }
}
