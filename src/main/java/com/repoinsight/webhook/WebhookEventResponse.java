package com.repoinsight.webhook;

/**
 * Response returned after processing a GitHub webhook delivery.
 */
public record WebhookEventResponse(
        String event,
        String deliveryId,
        String repository,
        String action,
        String jobId,
        String message
) {
}
