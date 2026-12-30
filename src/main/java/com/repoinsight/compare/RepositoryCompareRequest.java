package com.repoinsight.compare;

import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for comparing two branches, tags, or commits in a GitHub repository.
 */
public record RepositoryCompareRequest(
        @NotBlank(message = "Base ref is required")
        String base,
        @NotBlank(message = "Head ref is required")
        String head,
        Integer maxFiles
) {
    public static final int DEFAULT_MAX_FILES = 15;
    public static final int MAX_FILES_LIMIT = 30;

    public int effectiveMaxFiles() {
        if (maxFiles == null || maxFiles <= 0) {
            return DEFAULT_MAX_FILES;
        }
        return Math.min(maxFiles, MAX_FILES_LIMIT);
    }
}
