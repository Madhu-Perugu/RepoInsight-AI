package com.repoinsight.github;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Subset of GitHub's repository metadata payload returned by {@code GET /repos/{owner}/{repo}}.
 */
public record GitHubRepositoryResponse(
        @JsonProperty("full_name") String fullName,
        String description,
        @JsonProperty("default_branch") String defaultBranch,
        String language,
        @JsonProperty("stargazers_count") int stargazersCount,
        @JsonProperty("forks_count") int forksCount,
        @JsonProperty("html_url") String htmlUrl
) {
}
