package com.repoinsight.stack;

import com.repoinsight.github.GitHubClient;
import com.repoinsight.github.GitHubRepositoryResponse;
import com.repoinsight.github.GitHubTreeEntry;
import com.repoinsight.github.GitHubTreeResponse;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Inspects a GitHub repository's manifest files to detect ecosystems and parse dependencies.
 */
@Service
public class TechStackService {

    private static final int MAX_MANIFESTS_TO_FETCH = 10;

    private static final Map<String, String> MANIFEST_ECOSYSTEMS = Map.ofEntries(
            Map.entry("pom.xml", "Java / Maven"),
            Map.entry("build.gradle", "Java / Gradle"),
            Map.entry("build.gradle.kts", "Kotlin / Gradle"),
            Map.entry("package.json", "Node.js / npm"),
            Map.entry("requirements.txt", "Python"),
            Map.entry("pyproject.toml", "Python"),
            Map.entry("go.mod", "Go"),
            Map.entry("Cargo.toml", "Rust"),
            Map.entry("Dockerfile", "Docker"),
            Map.entry("docker-compose.yml", "Docker Compose")
    );

    private final GitHubClient gitHubClient;
    private final TechStackParser parser;

    public TechStackService(GitHubClient gitHubClient, TechStackParser parser) {
        this.gitHubClient = gitHubClient;
        this.parser = parser;
    }

    public TechStackReport analyzeStack(String owner, String repo, String branch) {
        GitHubRepositoryResponse metadata = gitHubClient.fetchRepository(owner, repo);
        String targetBranch = (branch != null && !branch.isBlank()) ? branch : metadata.defaultBranch();
        GitHubTreeResponse tree = gitHubClient.fetchRepositoryTree(owner, repo, targetBranch);

        List<String> manifests = tree.tree() == null
                ? List.of()
                : tree.tree().stream()
                        .filter(entry -> "blob".equals(entry.type()))
                        .map(GitHubTreeEntry::path)
                        .filter(TechStackService::isManifest)
                        .limit(MAX_MANIFESTS_TO_FETCH)
                        .toList();

        Set<String> ecosystems = new LinkedHashSet<>();
        List<DependencyInfo> dependencies = new ArrayList<>();

        for (String manifestPath : manifests) {
            String fileName = fileName(manifestPath);
            String ecosystem = MANIFEST_ECOSYSTEMS.get(fileName);
            if (ecosystem != null) {
                ecosystems.add(ecosystem);
            }
            if (isParseableManifest(fileName)) {
                String content = gitHubClient.fetchFileContent(owner, repo, manifestPath, targetBranch);
                dependencies.addAll(parser.parse(manifestPath, content));
            }
        }

        return new TechStackReport(
                metadata.fullName(),
                targetBranch,
                metadata.language(),
                List.copyOf(ecosystems),
                manifests,
                dependencies.size(),
                dependencies
        );
    }

    private static boolean isManifest(String path) {
        if (path == null || path.contains("node_modules/") || path.contains("target/")) {
            return false;
        }
        return MANIFEST_ECOSYSTEMS.containsKey(fileName(path));
    }

    private static boolean isParseableManifest(String fileName) {
        return "pom.xml".equals(fileName)
                || "package.json".equals(fileName)
                || "requirements.txt".equals(fileName)
                || "go.mod".equals(fileName);
    }

    private static String fileName(String path) {
        return path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
    }
}
