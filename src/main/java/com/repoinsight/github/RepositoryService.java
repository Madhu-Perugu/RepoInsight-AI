package com.repoinsight.github;

import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Orchestrates repository metadata and file retrieval from GitHub.
 */
@Service
public class RepositoryService {

    private final GitHubClient gitHubClient;

    public RepositoryService(GitHubClient gitHubClient) {
        this.gitHubClient = gitHubClient;
    }

    public RepositorySummary getRepositorySummary(String owner, String repo, String branch) {
        GitHubRepositoryResponse metadata = gitHubClient.fetchRepository(owner, repo);
        String targetBranch = (branch != null && !branch.isBlank())
                ? branch
                : metadata.defaultBranch();

        GitHubTreeResponse tree = gitHubClient.fetchRepositoryTree(owner, repo, targetBranch);
        List<String> files = tree.tree() == null
                ? List.of()
                : tree.tree().stream()
                        .filter(entry -> "blob".equals(entry.type()))
                        .map(GitHubTreeEntry::path)
                        .toList();

        return new RepositorySummary(
                metadata.fullName(),
                metadata.description(),
                metadata.defaultBranch(),
                targetBranch,
                metadata.language(),
                metadata.stargazersCount(),
                metadata.forksCount(),
                metadata.htmlUrl(),
                tree.truncated(),
                files.size(),
                files
        );
    }

    public RepositoryFileResponse getFileContent(String owner, String repo, String path, String ref) {
        String content = gitHubClient.fetchFileContent(owner, repo, path, ref);
        return new RepositoryFileResponse(owner, repo, path, ref, content);
    }
}
