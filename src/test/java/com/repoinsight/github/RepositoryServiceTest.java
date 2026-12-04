package com.repoinsight.github;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryServiceTest {

    @Mock
    private GitHubClient gitHubClient;

    @InjectMocks
    private RepositoryService repositoryService;

    @Test
    void getRepositorySummaryUsesDefaultBranchAndFiltersBlobEntries() {
        GitHubRepositoryResponse metadata = new GitHubRepositoryResponse(
                "octocat/Hello-World",
                "My first repository",
                "main",
                "Java",
                42,
                10,
                "https://github.com/octocat/Hello-World"
        );
        GitHubTreeResponse tree = new GitHubTreeResponse(
                "abc123",
                false,
                List.of(
                        new GitHubTreeEntry("src", "tree", null, "sha-dir"),
                        new GitHubTreeEntry("README.md", "blob", 120L, "sha-1"),
                        new GitHubTreeEntry("src/Main.java", "blob", 256L, "sha-2")
                )
        );

        when(gitHubClient.fetchRepository("octocat", "Hello-World")).thenReturn(metadata);
        when(gitHubClient.fetchRepositoryTree("octocat", "Hello-World", "main")).thenReturn(tree);

        RepositorySummary summary = repositoryService.getRepositorySummary("octocat", "Hello-World", null);

        assertThat(summary.fullName()).isEqualTo("octocat/Hello-World");
        assertThat(summary.branch()).isEqualTo("main");
        assertThat(summary.fileCount()).isEqualTo(2);
        assertThat(summary.files()).containsExactly("README.md", "src/Main.java");
        verify(gitHubClient).fetchRepositoryTree("octocat", "Hello-World", "main");
    }

    @Test
    void getRepositorySummaryUsesExplicitBranchWhenProvided() {
        GitHubRepositoryResponse metadata = new GitHubRepositoryResponse(
                "octocat/Hello-World",
                "My first repository",
                "main",
                "Java",
                42,
                10,
                "https://github.com/octocat/Hello-World"
        );
        GitHubTreeResponse tree = new GitHubTreeResponse("def456", false, List.of());

        when(gitHubClient.fetchRepository("octocat", "Hello-World")).thenReturn(metadata);
        when(gitHubClient.fetchRepositoryTree("octocat", "Hello-World", "develop")).thenReturn(tree);

        RepositorySummary summary = repositoryService.getRepositorySummary("octocat", "Hello-World", "develop");

        assertThat(summary.branch()).isEqualTo("develop");
        assertThat(summary.fileCount()).isZero();
        verify(gitHubClient).fetchRepositoryTree("octocat", "Hello-World", "develop");
    }
}
