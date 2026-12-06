package com.repoinsight.github;

/**
 * Single changed file entry returned by {@code GET /repos/{owner}/{repo}/pulls/{pullNumber}/files}.
 */
public record GitHubPullRequestFile(
        String filename,
        String status,
        int additions,
        int deletions,
        int changes,
        String patch
) {
}
