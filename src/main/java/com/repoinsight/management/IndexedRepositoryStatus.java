package com.repoinsight.management;

import java.time.Instant;

/**
 * Status summary for a repository stored in RepoInsight AI's index.
 */
public record IndexedRepositoryStatus(
        String fullName,
        String defaultBranch,
        String language,
        int stars,
        int forks,
        String url,
        long chunkCount,
        Instant indexedAt
) {
}
