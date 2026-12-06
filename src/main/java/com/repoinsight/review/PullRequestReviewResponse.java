package com.repoinsight.review;

import java.time.Instant;
import java.util.List;

/**
 * AI-generated review of a GitHub Pull Request's code diffs.
 */
public record PullRequestReviewResponse(
        String repository,
        int pullNumber,
        String title,
        String state,
        String url,
        String model,
        int filesReviewed,
        List<String> reviewedFiles,
        String review,
        Instant generatedAt
) {
}
