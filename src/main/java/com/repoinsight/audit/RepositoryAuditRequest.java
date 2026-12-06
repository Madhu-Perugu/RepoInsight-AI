package com.repoinsight.audit;

/**
 * Optional configuration for generating a repository-wide audit report.
 */
public record RepositoryAuditRequest(
        AuditFocus focus,
        Integer maxChunks
) {
    public static final int DEFAULT_MAX_CHUNKS = 15;
    public static final int MAX_CHUNKS_LIMIT = 40;

    public AuditFocus effectiveFocus() {
        return focus != null ? focus : AuditFocus.FULL;
    }

    public int effectiveMaxChunks() {
        if (maxChunks == null || maxChunks <= 0) {
            return DEFAULT_MAX_CHUNKS;
        }
        return Math.min(maxChunks, MAX_CHUNKS_LIMIT);
    }
}
