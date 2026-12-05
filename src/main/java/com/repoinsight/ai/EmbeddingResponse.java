package com.repoinsight.ai;

import java.util.List;

/**
 * OpenAI-compatible embedding response payload returned by OmniRoute / Gemini.
 */
public record EmbeddingResponse(
        List<EmbeddingData> data
) {
    public record EmbeddingData(int index, float[] embedding) {
    }
}
