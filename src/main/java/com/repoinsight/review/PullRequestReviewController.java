package com.repoinsight.review;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "Pull Request Review", description = "AI code review for GitHub Pull Request diffs")
public class PullRequestReviewController {

    private final PullRequestReviewService reviewService;

    public PullRequestReviewController(PullRequestReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @PostMapping
    @Operation(summary = "Review a GitHub Pull Request's code diffs")
    public PullRequestReviewResponse reviewPullRequest(
            @PathVariable String owner,
            @PathVariable String repo,
            @PathVariable int pullNumber,
            @RequestBody(required = false) PullRequestReviewRequest request
    ) {
        return reviewService.reviewPullRequest(owner, repo, pullNumber, request);
    }
}
