package com.repoinsight.compare;

import java.time.Instant;
import java.util.List;

/**
 * AI-generated changelog and risk summary comparing two Git refs.
 */
public record RepositoryCompareResponse(
        String repository,
        String base,
        String head,
        String status,
        int aheadBy,
        int behindBy,
        int totalCommits,
        String url,
        String model,
        List<String> filesAnalyzed,
        String summary,
        Instant generatedAt
) {
}
