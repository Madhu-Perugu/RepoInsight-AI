package com.repoinsight.review;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.repoinsight.github.GitHubApiException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(PullRequestReviewController.class)
class PullRequestReviewControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PullRequestReviewService reviewService;

    @Test
    void reviewPullRequestReturnsStructuredReview() throws Exception {
        PullRequestReviewResponse response = new PullRequestReviewResponse(
                "octocat/Hello-World",
                7,
                "Fix null check",
                "open",
                "https://github.com/octocat/Hello-World/pull/7",
                "gemini-2.5-flash",
                1,
                List.of("src/App.java"),
                "1. Summary of Changes...",
                Instant.now()
        );

        when(reviewService.reviewPullRequest(eq("octocat"), eq("Hello-World"), eq(7), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/pulls/7/review")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "focus": "concurrency",
                                  "maxFiles": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pullNumber").value(7))
                .andExpect(jsonPath("$.filesReviewed").value(1))
                .andExpect(jsonPath("$.reviewedFiles[0]").value("src/App.java"));
    }

    @Test
    void reviewPullRequestMapsGitHubNotFoundTo404() throws Exception {
        when(reviewService.reviewPullRequest(eq("octocat"), eq("Hello-World"), eq(999), any()))
                .thenThrow(new GitHubApiException(HttpStatus.NOT_FOUND, "PR not found"));

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/pulls/999/review"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("GitHub API Error"));
    }
}
