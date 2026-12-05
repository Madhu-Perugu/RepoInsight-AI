package com.repoinsight.ingestion;

import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Component;

/**
 * Filters repository file paths to include indexable source, config, and documentation files
 * while excluding build outputs, dependencies, and binary assets.
 */
@Component
public class SourceFileFilter {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of(
            ".java", ".kt", ".kts", ".py", ".js", ".jsx", ".ts", ".tsx",
            ".go", ".rs", ".c", ".cpp", ".h", ".hpp", ".cs",
            ".sql", ".xml", ".yml", ".yaml", ".json", ".properties", ".toml",
            ".md", ".txt", ".sh"
    );

    private static final Set<String> ALLOWED_FILENAMES = Set.of(
            "Dockerfile", "Makefile", "pom.xml", "build.gradle", "build.gradle.kts", "README"
    );

    private static final List<String> IGNORED_PREFIXES = List.of(
            ".git/", "target/", "build/", "dist/", "node_modules/", ".idea/", ".vscode/"
    );

    private static final Set<String> IGNORED_FILENAMES = Set.of(
            "package-lock.json", "yarn.lock", "pnpm-lock.yaml"
    );

    public boolean isIndexable(String path) {
        if (path == null || path.isBlank()) {
            return false;
        }
        for (String prefix : IGNORED_PREFIXES) {
            if (path.startsWith(prefix) || path.contains("/" + prefix)) {
                return false;
            }
        }
        String fileName = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
        if (IGNORED_FILENAMES.contains(fileName)) {
            return false;
        }
        if (ALLOWED_FILENAMES.contains(fileName)) {
            return true;
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0) {
            return false;
        }
        String extension = fileName.substring(dotIndex).toLowerCase();
        return ALLOWED_EXTENSIONS.contains(extension);
    }
}
