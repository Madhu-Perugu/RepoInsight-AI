package com.repoinsight.stack;

import java.util.List;

/**
 * Structured technology stack and dependency inventory for a GitHub repository.
 */
public record TechStackReport(
        String repository,
        String branch,
        String primaryLanguage,
        List<String> ecosystems,
        List<String> manifests,
        int dependencyCount,
        List<DependencyInfo> dependencies
) {
}
