package com.repoinsight.webhook;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class WebhookSignatureVerifierTest {

    @Test
    void bypassesVerificationWhenSecretIsBlank() {
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier(new WebhookProperties(""));
        assertThat(verifier.isValid("{\"zen\":\"keep it logically awesome\"}", null)).isTrue();
    }

    @Test
    void acceptsValidHmacSha256Signature() {
        String secret = "top-secret";
        String payload = "{\"ref\":\"refs/heads/main\"}";
        String signature = "sha256=" + WebhookSignatureVerifier.computeHmacSha256Hex(secret, payload);

        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier(new WebhookProperties(secret));
        assertThat(verifier.isValid(payload, signature)).isTrue();
    }

    @Test
    void rejectsMissingOrInvalidSignatureWhenSecretConfigured() {
        WebhookSignatureVerifier verifier = new WebhookSignatureVerifier(new WebhookProperties("top-secret"));
        assertThat(verifier.isValid("{\"a\":1}", null)).isFalse();
        assertThat(verifier.isValid("{\"a\":1}", "sha256=deadbeef")).isFalse();
    }
}
