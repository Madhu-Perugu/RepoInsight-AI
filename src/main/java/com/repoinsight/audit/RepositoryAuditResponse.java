package com.repoinsight.audit;

import java.time.Instant;
import java.util.List;

/**
 * Structured repository-wide architecture, bug, and improvement audit report.
 */
public record RepositoryAuditResponse(
        String repository,
        String language,
        String defaultBranch,
        AuditFocus focus,
        String model,
        int chunksAnalyzed,
        List<String> analyzedFiles,
        String report,
        Instant generatedAt
) {
}
