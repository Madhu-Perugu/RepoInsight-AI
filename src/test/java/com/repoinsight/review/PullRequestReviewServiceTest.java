package com.repoinsight.review;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.github.GitHubClient;
import com.repoinsight.github.GitHubPullRequestFile;
import com.repoinsight.github.GitHubPullRequestResponse;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PullRequestReviewServiceTest {

    @Mock
    private GitHubClient gitHubClient;

    @Mock
    private OmniRouteClient omniRouteClient;

    @InjectMocks
    private PullRequestReviewService reviewService;

    @Test
    void reviewPullRequestFiltersBinaryFilesAndCallsLlm() {
        when(gitHubClient.fetchPullRequest("octocat", "Hello-World", 7))
                .thenReturn(new GitHubPullRequestResponse(
                        7, "Fix null check", "Adds guard", "open",
                        "https://github.com/octocat/Hello-World/pull/7", 2, 5, 1
                ));
        when(gitHubClient.fetchPullRequestFiles("octocat", "Hello-World", 7))
                .thenReturn(List.of(
                        new GitHubPullRequestFile("logo.png", "modified", 0, 0, 0, null),
                        new GitHubPullRequestFile("src/App.java", "modified", 5, 1, 6, "@@ -1,2 +1,6 @@\n+if (x == null) return;")
                ));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");
        when(omniRouteClient.chat(anyString(), contains("Special Focus: null safety")))
                .thenReturn("Looks good; null guard is clean.");

        PullRequestReviewResponse response = reviewService.reviewPullRequest(
                "octocat", "Hello-World", 7, new PullRequestReviewRequest("null safety", 10)
        );

        assertThat(response.pullNumber()).isEqualTo(7);
        assertThat(response.filesReviewed()).isEqualTo(1);
        assertThat(response.reviewedFiles()).containsExactly("src/App.java");
        assertThat(response.review()).isEqualTo("Looks good; null guard is clean.");
    }

    @Test
    void reviewPullRequestSkipsLlmWhenNoPatchesExist() {
        when(gitHubClient.fetchPullRequest("octocat", "Hello-World", 8))
                .thenReturn(new GitHubPullRequestResponse(
                        8, "Add image", null, "open",
                        "https://github.com/octocat/Hello-World/pull/8", 1, 0, 0
                ));
        when(gitHubClient.fetchPullRequestFiles("octocat", "Hello-World", 8))
                .thenReturn(List.of(
                        new GitHubPullRequestFile("banner.png", "added", 0, 0, 0, null)
                ));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");

        PullRequestReviewResponse response = reviewService.reviewPullRequest("octocat", "Hello-World", 8, null);

        assertThat(response.filesReviewed()).isZero();
        assertThat(response.reviewedFiles()).isEmpty();
        assertThat(response.review()).contains("No text diff patches were available");
        verify(omniRouteClient, never()).chat(any(), any());
    }
}
