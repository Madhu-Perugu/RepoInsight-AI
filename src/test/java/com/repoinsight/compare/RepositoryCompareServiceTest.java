package com.repoinsight.compare;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.github.GitHubClient;
import com.repoinsight.github.GitHubCompareResponse;
import com.repoinsight.github.GitHubPullRequestFile;
import com.repoinsight.history.AnalysisHistoryStore;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryCompareServiceTest {

    @Mock
    private GitHubClient gitHubClient;

    @Mock
    private OmniRouteClient omniRouteClient;

    @Mock
    private AnalysisHistoryStore historyStore;

    @InjectMocks
    private RepositoryCompareService compareService;

    @Test
    void compareGeneratesChangelogAndRecordsHistory() {
        when(gitHubClient.fetchComparison("octocat", "Hello-World", "v1.0.0", "main"))
                .thenReturn(new GitHubCompareResponse(
                        "ahead", 2, 0, 2, "https://github.com/octocat/Hello-World/compare/v1.0.0...main",
                        List.of(new GitHubCompareResponse.CommitEntry("sha1", new GitHubCompareResponse.CommitDetail("feat: add health"))),
                        List.of(new GitHubPullRequestFile("App.java", "modified", 4, 1, 5, "@@ -1 +1 @@\n+new"))
                ));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");
        when(omniRouteClient.chat(anyString(), contains("feat: add health")))
                .thenReturn("1. Changelog Summary\n- Added health");

        RepositoryCompareResponse response = compareService.compare(
                "octocat", "Hello-World", new RepositoryCompareRequest("v1.0.0", "main", 10)
        );

        assertThat(response.totalCommits()).isEqualTo(2);
        assertThat(response.filesAnalyzed()).containsExactly("App.java");
        assertThat(response.summary()).contains("Added health");
        verify(historyStore).record("COMPARE", "octocat/Hello-World", "v1.0.0...main", "gemini-2.5-flash", "Compare v1.0.0...main", "1. Changelog Summary\n- Added health");
    }

    @Test
    void compareSkipsLlmWhenNoDifferences() {
        when(gitHubClient.fetchComparison("octocat", "Hello-World", "main", "main"))
                .thenReturn(new GitHubCompareResponse("identical", 0, 0, 0, "", List.of(), List.of()));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");

        RepositoryCompareResponse response = compareService.compare(
                "octocat", "Hello-World", new RepositoryCompareRequest("main", "main", null)
        );

        assertThat(response.summary()).contains("No differences found");
        verify(omniRouteClient, never()).chat(any(), any());
    }
}
