package com.repoinsight.rag;

/**
 * Exception thrown when querying a repository that has not been indexed yet.
 */
public class RepositoryNotIndexedException extends RuntimeException {

    public RepositoryNotIndexedException(String fullName) {
        super("Repository '" + fullName + "' has not been indexed yet. Call POST /api/v1/repositories/"
                + fullName + "/index first.");
    }
}
