package com.repoinsight.ingestion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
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
@Tag(name = "Ingestion & Indexing", description = "Index, chunk, and embed GitHub repositories into pgvector")
public class RepositoryIndexingController {

    private final RepositoryIndexingService indexingService;
    private final AsyncIndexingService asyncIndexingService;

    public RepositoryIndexingController(
            RepositoryIndexingService indexingService,
            AsyncIndexingService asyncIndexingService
    ) {
        this.indexingService = indexingService;
        this.asyncIndexingService = asyncIndexingService;
    }

    @PostMapping
    @Operation(summary = "Index a repository's source files synchronously")
    public IndexingResult indexRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestBody(required = false) IndexingRequest request
    ) {
        return indexingService.indexRepository(owner, repo, request);
    }

    @PostMapping("/async")
    @Operation(summary = "Queue an asynchronous repository indexing job")
    public ResponseEntity<IndexingJob> indexRepositoryAsync(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestBody(required = false) IndexingRequest request
    ) {
        return ResponseEntity.accepted().body(asyncIndexingService.startIndexing(owner, repo, request));
    }
}
