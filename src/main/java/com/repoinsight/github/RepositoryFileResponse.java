package com.repoinsight.github;

/**
 * API response containing the raw content of a single file in a GitHub repository.
 */
public record RepositoryFileResponse(
        String owner,
        String repo,
        String path,
        String ref,
        String content
) {
}
