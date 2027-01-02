package com.repoinsight.stack;

/**
 * Represents a parsed dependency from a repository manifest file.
 */
public record DependencyInfo(
        String ecosystem,
        String name,
        String version,
        String scope
) {
}
