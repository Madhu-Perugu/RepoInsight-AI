package com.repoinsight.webhook;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.repoinsight.ingestion.AsyncIndexingService;
import com.repoinsight.ingestion.IndexingJob;
import com.repoinsight.ingestion.IndexingJobStatus;
import com.repoinsight.review.AsyncPullRequestReviewWorker;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(GitHubWebhookController.class)
class GitHubWebhookControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private WebhookSignatureVerifier signatureVerifier;

    @MockitoBean
    private AsyncIndexingService asyncIndexingService;

    @MockitoBean
    private AsyncPullRequestReviewWorker asyncReviewWorker;

    @Test
    void pingEventReturnsPong() throws Exception {
        when(signatureVerifier.isValid(any(), any())).thenReturn(true);

        mockMvc.perform(post("/api/v1/webhooks/github")
                        .header("X-GitHub-Event", "ping")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("pong"));
    }

    @Test
    void pushEventQueuesAsyncIndexingJob() throws Exception {
        when(signatureVerifier.isValid(any(), any())).thenReturn(true);
        when(asyncIndexingService.startIndexing(eq("octocat"), eq("Hello-World"), any()))
                .thenReturn(new IndexingJob(
                        "job-99", "octocat/Hello-World", "main",
                        IndexingJobStatus.QUEUED, null, null, Instant.now(), Instant.now(), null
                ));

        mockMvc.perform(post("/api/v1/webhooks/github")
                        .header("X-GitHub-Event", "push")
                        .header("X-GitHub-Delivery", "del-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ref": "refs/heads/main",
                                  "repository": {
                                    "name": "Hello-World",
                                    "owner": { "login": "octocat" }
                                  }
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").value("job-99"))
                .andExpect(jsonPath("$.repository").value("octocat/Hello-World"));
    }

    @Test
    void invalidSignatureReturnsUnauthorized() throws Exception {
        when(signatureVerifier.isValid(any(), any())).thenReturn(false);

        mockMvc.perform(post("/api/v1/webhooks/github")
                        .header("X-GitHub-Event", "push")
                        .header("X-Hub-Signature-256", "sha256=bad")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Invalid Webhook Signature"));
    }

    @Test
    void pullRequestOpenedQueuesAsyncReview() throws Exception {
        when(signatureVerifier.isValid(any(), any())).thenReturn(true);

        mockMvc.perform(post("/api/v1/webhooks/github")
                        .header("X-GitHub-Event", "pull_request")
                        .header("X-GitHub-Delivery", "del-pr-1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "opened",
                                  "number": 12,
                                  "repository": {
                                    "name": "Hello-World",
                                    "owner": { "login": "octocat" }
                                  }
                                }
                                """))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.repository").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.action").value("opened"));

        verify(asyncReviewWorker).reviewAndComment("octocat", "Hello-World", 12);
    }

    @Test
    void pullRequestClosedIsIgnored() throws Exception {
        when(signatureVerifier.isValid(any(), any())).thenReturn(true);

        mockMvc.perform(post("/api/v1/webhooks/github")
                        .header("X-GitHub-Event", "pull_request")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "action": "closed",
                                  "number": 12,
                                  "repository": {
                                    "name": "Hello-World",
                                    "owner": { "login": "octocat" }
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Pull request action ignored"));

        verify(asyncReviewWorker, never()).reviewAndComment("octocat", "Hello-World", 12);
    }
}
