package com.repoinsight.rag;

/**
 * A retrieved source-code chunk citation used to ground an AI answer or search result.
 */
public record CodeReference(
        String filePath,
        int chunkIndex,
        Double similarity,
        String content
) {
}
