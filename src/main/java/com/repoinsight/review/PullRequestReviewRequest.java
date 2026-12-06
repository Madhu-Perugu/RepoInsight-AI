package com.repoinsight.review;

/**
 * Optional configuration for reviewing a GitHub Pull Request.
 */
public record PullRequestReviewRequest(
        String focus,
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
