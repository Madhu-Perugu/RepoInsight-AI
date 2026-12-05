package com.repoinsight.persistence;

import java.time.Instant;

/**
 * Persisted source-code chunk and optional similarity score from pgvector search.
 */
public record CodeChunk(
        Long id,
        Long repositoryId,
        String filePath,
        int chunkIndex,
        String content,
        Double similarity,
        Instant createdAt
) {
}
