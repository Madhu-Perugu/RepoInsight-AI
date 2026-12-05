package com.repoinsight.ingestion;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for triggering repository ingestion, chunking, and embedding generation.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}/index")
public class RepositoryIndexingController {

    private final RepositoryIndexingService indexingService;

    public RepositoryIndexingController(RepositoryIndexingService indexingService) {
        this.indexingService = indexingService;
    }

    @PostMapping
    public IndexingResult indexRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestBody(required = false) IndexingRequest request
    ) {
        return indexingService.indexRepository(owner, repo, request);
    }
}
