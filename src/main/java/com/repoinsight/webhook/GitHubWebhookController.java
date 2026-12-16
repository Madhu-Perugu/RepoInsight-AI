package com.repoinsight.webhook;

import com.repoinsight.ingestion.AsyncIndexingService;
import com.repoinsight.ingestion.IndexingJob;
import com.repoinsight.ingestion.IndexingRequest;
import com.repoinsight.review.AsyncPullRequestReviewWorker;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Receives GitHub webhook events and triggers asynchronous repository re-indexing on {@code push}.
 */
@RestController
@RequestMapping("/api/v1/webhooks/github")
@Tag(name = "Webhooks", description = "GitHub webhook listener with HMAC-SHA256 verification")
public class GitHubWebhookController {

    private static final String REFS_HEADS_PREFIX = "refs/heads/";
    private static final Set<String> REVIEWABLE_PR_ACTIONS = Set.of("opened", "synchronize", "reopened");

    private final WebhookSignatureVerifier signatureVerifier;
    private final AsyncIndexingService asyncIndexingService;
    private final AsyncPullRequestReviewWorker asyncReviewWorker;
    private final JsonMapper jsonMapper;

    public GitHubWebhookController(
            WebhookSignatureVerifier signatureVerifier,
            AsyncIndexingService asyncIndexingService,
            AsyncPullRequestReviewWorker asyncReviewWorker,
            JsonMapper jsonMapper
    ) {
        this.signatureVerifier = signatureVerifier;
        this.asyncIndexingService = asyncIndexingService;
        this.asyncReviewWorker = asyncReviewWorker;
        this.jsonMapper = jsonMapper;
    }

    @PostMapping
    @Operation(summary = "Handle GitHub ping, push, and pull_request webhook events")
    public ResponseEntity<?> handleWebhook(
            @RequestHeader(value = "X-GitHub-Event", defaultValue = "unknown") String event,
            @RequestHeader(value = "X-GitHub-Delivery", required = false) String deliveryId,
            @RequestHeader(value = "X-Hub-Signature-256", required = false) String signature,
            @RequestBody String payload
    ) {
        if (!signatureVerifier.isValid(payload, signature)) {
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid or missing X-Hub-Signature-256 signature"
            );
            problem.setTitle("Invalid Webhook Signature");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
        }

        if ("ping".equalsIgnoreCase(event)) {
            return ResponseEntity.ok(new WebhookEventResponse(event, deliveryId, null, null, null, "pong"));
        }

        if ("push".equalsIgnoreCase(event)) {
            JsonNode root = jsonMapper.readTree(payload);
            String owner = root.path("repository").path("owner").path("login").asString("");
            String repo = root.path("repository").path("name").asString("");
            String ref = root.path("ref").asString("");

            if (owner.isBlank() || repo.isBlank()) {
                return ResponseEntity.badRequest().body(new WebhookEventResponse(
                        event, deliveryId, null, null, null, "Missing repository owner/name in push payload"
                ));
            }

            String branch = ref.startsWith(REFS_HEADS_PREFIX)
                    ? ref.substring(REFS_HEADS_PREFIX.length())
                    : null;

            IndexingJob job = asyncIndexingService.startIndexing(owner, repo, new IndexingRequest(branch, null, true));
            return ResponseEntity.accepted().body(new WebhookEventResponse(
                    event,
                    deliveryId,
                    owner + "/" + repo,
                    null,
                    job.jobId(),
                    "Queued asynchronous re-indexing"
            ));
        }

        if ("pull_request".equalsIgnoreCase(event)) {
            JsonNode root = jsonMapper.readTree(payload);
            String action = root.path("action").asString("");
            if (!REVIEWABLE_PR_ACTIONS.contains(action)) {
                return ResponseEntity.ok(new WebhookEventResponse(
                        event, deliveryId, null, action, null, "Pull request action ignored"
                ));
            }

            String owner = root.path("repository").path("owner").path("login").asString("");
            String repo = root.path("repository").path("name").asString("");
            int pullNumber = root.path("number").asInt(0);
            if (pullNumber <= 0) {
                pullNumber = root.path("pull_request").path("number").asInt(0);
            }

            if (owner.isBlank() || repo.isBlank() || pullNumber <= 0) {
                return ResponseEntity.badRequest().body(new WebhookEventResponse(
                        event, deliveryId, null, action, null, "Missing repository or PR number in payload"
                ));
            }

            asyncReviewWorker.reviewAndComment(owner, repo, pullNumber);
            return ResponseEntity.accepted().body(new WebhookEventResponse(
                    event,
                    deliveryId,
                    owner + "/" + repo,
                    action,
                    null,
                    "Queued asynchronous pull request review for #" + pullNumber
            ));
        }

        return ResponseEntity.ok(new WebhookEventResponse(event, deliveryId, null, null, null, "Event ignored"));
    }
}
