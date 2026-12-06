package com.repoinsight.review;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for AI-powered GitHub Pull Request diff reviews.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}/pulls/{pullNumber}/review")
public class PullRequestReviewController {

    private final PullRequestReviewService reviewService;

    public PullRequestReviewController(PullRequestReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    public PullRequestReviewResponse reviewPullRequest(
            @PathVariable String owner,
            @PathVariable String repo,
            @PathVariable int pullNumber,
            @RequestBody(required = false) PullRequestReviewRequest request
    ) {
        return reviewService.reviewPullRequest(owner, repo, pullNumber, request);
    }
}
