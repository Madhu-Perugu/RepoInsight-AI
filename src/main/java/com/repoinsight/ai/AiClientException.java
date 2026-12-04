package com.repoinsight.ai;

/**
 * Exception thrown when communicating with the AI gateway (OmniRoute / Gemini) fails.
 */
public class AiClientException extends RuntimeException {

    public AiClientException(String message) {
        super(message);
    }

    public AiClientException(String message, Throwable cause) {
        super(message, cause);
    }
}
