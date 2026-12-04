package com.repoinsight.github;

/**
 * Single entry in a GitHub Git tree response ({@code blob} for files, {@code tree} for directories).
 */
public record GitHubTreeEntry(
        String path,
        String type,
        Long size,
        String sha
) {
}
