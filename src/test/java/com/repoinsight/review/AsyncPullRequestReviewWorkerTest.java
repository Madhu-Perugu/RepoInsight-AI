package com.repoinsight.review;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.github.GitHubClient;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AsyncPullRequestReviewWorkerTest {

    @Mock
    private PullRequestReviewService reviewService;

    @Mock
    private GitHubClient gitHubClient;

    @InjectMocks
    private AsyncPullRequestReviewWorker worker;

    @Test
    void postsCommentWhenTokenIsConfiguredAndFilesWereReviewed() {
        when(reviewService.reviewPullRequest("octocat", "Hello-World", 7, null))
                .thenReturn(new PullRequestReviewResponse(
                        "octocat/Hello-World", 7, "Fix bug", "open",
                        "https://github.com/octocat/Hello-World/pull/7",
                        "gemini-2.5-flash", 1, List.of("App.java"),
                        "Looks clean.", Instant.now()
                ));
        when(gitHubClient.hasToken()).thenReturn(true);

        worker.reviewAndComment("octocat", "Hello-World", 7);

        verify(gitHubClient).postPullRequestComment(
                eq("octocat"), eq("Hello-World"), eq(7), contains("## RepoInsight AI Review\n\nLooks clean.")
        );
    }

    @Test
    void skipsCommentWhenTokenIsMissing() {
        when(reviewService.reviewPullRequest("octocat", "Hello-World", 7, null))
                .thenReturn(new PullRequestReviewResponse(
                        "octocat/Hello-World", 7, "Fix bug", "open",
                        "https://github.com/octocat/Hello-World/pull/7",
                        "gemini-2.5-flash", 1, List.of("App.java"),
                        "Looks clean.", Instant.now()
                ));
        when(gitHubClient.hasToken()).thenReturn(false);

        worker.reviewAndComment("octocat", "Hello-World", 7);

        verify(gitHubClient, never()).postPullRequestComment(anyString(), anyString(), anyInt(), anyString());
    }
}
