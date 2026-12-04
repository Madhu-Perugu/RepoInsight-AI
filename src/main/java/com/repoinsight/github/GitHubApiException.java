package com.repoinsight.github;

import org.springframework.http.HttpStatusCode;

/**
 * Exception thrown when the GitHub REST API returns an error status.
 */
public class GitHubApiException extends RuntimeException {

    private final HttpStatusCode statusCode;

    public GitHubApiException(HttpStatusCode statusCode, String message) {
        super(message);
        this.statusCode = statusCode;
    }

    public HttpStatusCode getStatusCode() {
        return statusCode;
    }
}
