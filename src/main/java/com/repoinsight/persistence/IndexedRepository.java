package com.repoinsight.persistence;

import java.time.Instant;

/**
 * Persisted metadata for an indexed GitHub repository.
 */
public record IndexedRepository(
        Long id,
        String owner,
        String name,
        String fullName,
        String description,
        String defaultBranch,
        String language,
        int stars,
        int forks,
        String url,
        Instant indexedAt
) {
}
