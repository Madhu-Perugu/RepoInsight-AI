package com.repoinsight.github;

import java.util.List;

/**
 * Git tree payload returned by {@code GET /repos/{owner}/{repo}/git/trees/{branch}?recursive=1}.
 */
public record GitHubTreeResponse(
        String sha,
        boolean truncated,
        List<GitHubTreeEntry> tree
) {
}
