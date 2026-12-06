package com.repoinsight.github;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Subset of GitHub's pull request payload returned by {@code GET /repos/{owner}/{repo}/pulls/{pullNumber}}.
 */
public record GitHubPullRequestResponse(
        int number,
        String title,
        String body,
        String state,
        @JsonProperty("html_url") String htmlUrl,
        @JsonProperty("changed_files") int changedFiles,
        int additions,
        int deletions
) {
}
