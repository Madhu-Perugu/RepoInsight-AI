package com.repoinsight.github;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

/**
 * Subset of GitHub's compare payload returned by {@code GET /repos/{owner}/{repo}/compare/{base}...{head}}.
 */
public record GitHubCompareResponse(
        String status,
        @JsonProperty("ahead_by") int aheadBy,
        @JsonProperty("behind_by") int behindBy,
        @JsonProperty("total_commits") int totalCommits,
        @JsonProperty("html_url") String htmlUrl,
        List<CommitEntry> commits,
        List<GitHubPullRequestFile> files
) {
    public record CommitEntry(String sha, CommitDetail commit) {
    }

    public record CommitDetail(String message) {
    }
}
