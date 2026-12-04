package com.repoinsight.ai;

import java.util.List;

/**
 * OpenAI-compatible chat completion response payload returned by OmniRoute / Gemini.
 */
public record ChatCompletionResponse(
        String id,
        String model,
        List<Choice> choices
) {
    public record Choice(int index, Message message) {
    }

    public record Message(String role, String content) {
    }
}
