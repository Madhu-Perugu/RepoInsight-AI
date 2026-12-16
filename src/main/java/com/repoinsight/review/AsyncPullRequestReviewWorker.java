package com.repoinsight.review;

import com.repoinsight.github.GitHubClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Executes asynchronous GitHub Pull Request reviews triggered by webhooks and
 * optionally posts the review back as a GitHub PR comment when {@code GITHUB_TOKEN} is set.
 */
@Component
public class AsyncPullRequestReviewWorker {

    private static final Logger log = LoggerFactory.getLogger(AsyncPullRequestReviewWorker.class);

    private final PullRequestReviewService reviewService;
    private final GitHubClient gitHubClient;

    public AsyncPullRequestReviewWorker(PullRequestReviewService reviewService, GitHubClient gitHubClient) {
        this.reviewService = reviewService;
        this.gitHubClient = gitHubClient;
    }

    @Async
    public void reviewAndComment(String owner, String repo, int pullNumber) {
        try {
            PullRequestReviewResponse response = reviewService.reviewPullRequest(owner, repo, pullNumber, null);
            if (gitHubClient.hasToken() && response.filesReviewed() > 0) {
                String comment = "## RepoInsight AI Review\n\n" + response.review();
                gitHubClient.postPullRequestComment(owner, repo, pullNumber, comment);
            }
        } catch (Exception ex) {
            log.warn("Async PR review failed for {}/{}#{}: {}", owner, repo, pullNumber, ex.getMessage());
        }
    }
}
