package com.repoinsight.github;

import java.util.List;

/**
 * Clean API response summarizing a GitHub repository's metadata and file paths.
 */
public record RepositorySummary(
        String fullName,
        String description,
        String defaultBranch,
        String branch,
        String language,
        int stars,
        int forks,
        String url,
        boolean treeTruncated,
        int fileCount,
        List<String> files
) {
}
