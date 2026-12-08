package com.repoinsight.ingestion;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for polling asynchronous repository indexing job status.
 */
@RestController
@RequestMapping("/api/v1/index-jobs")
@Tag(name = "Ingestion & Indexing", description = "Index, chunk, and embed GitHub repositories into pgvector")
public class IndexingJobController {

    private final AsyncIndexingService asyncIndexingService;

    public IndexingJobController(AsyncIndexingService asyncIndexingService) {
        this.asyncIndexingService = asyncIndexingService;
    }

    @GetMapping
    @Operation(summary = "List all asynchronous indexing jobs")
    public List<IndexingJob> listJobs() {
        return asyncIndexingService.listJobs();
    }

    @GetMapping("/{jobId}")
    @Operation(summary = "Get status and result of an indexing job")
    public IndexingJob getJob(@PathVariable String jobId) {
        return asyncIndexingService.getJob(jobId);
    }
}
