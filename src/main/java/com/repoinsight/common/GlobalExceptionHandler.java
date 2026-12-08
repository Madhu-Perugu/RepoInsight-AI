package com.repoinsight.common;

import com.repoinsight.ai.AiClientException;
import com.repoinsight.github.GitHubApiException;
import com.repoinsight.ingestion.IndexingJobNotFoundException;
import com.repoinsight.rag.RepositoryNotIndexedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Translates domain and upstream API exceptions into RFC 7807 ProblemDetail responses.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(GitHubApiException.class)
    public ProblemDetail handleGitHubApiException(GitHubApiException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.getStatusCode(), ex.getMessage());
        problem.setTitle("GitHub API Error");
        return problem;
    }

    @ExceptionHandler(AiClientException.class)
    public ProblemDetail handleAiClientException(AiClientException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, ex.getMessage());
        problem.setTitle("AI Gateway Error");
        return problem;
    }

    @ExceptionHandler(RepositoryNotIndexedException.class)
    public ProblemDetail handleRepositoryNotIndexed(RepositoryNotIndexedException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Repository Not Indexed");
        return problem;
    }

    @ExceptionHandler(IndexingJobNotFoundException.class)
    public ProblemDetail handleIndexingJobNotFound(IndexingJobNotFoundException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
        problem.setTitle("Indexing Job Not Found");
        return problem;
    }
}
