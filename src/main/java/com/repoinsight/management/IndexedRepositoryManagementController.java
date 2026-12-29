package com.repoinsight.management;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for listing, checking status, and removing indexed repositories.
 */
@RestController
@RequestMapping("/api/v1/repositories")
@Tag(name = "Index Management", description = "List, inspect, and delete indexed repositories")
public class IndexedRepositoryManagementController {

    private final IndexedRepositoryManagementService managementService;

    public IndexedRepositoryManagementController(IndexedRepositoryManagementService managementService) {
        this.managementService = managementService;
    }

    @GetMapping
    @Operation(summary = "List all indexed repositories")
    public List<IndexedRepositoryStatus> listIndexedRepositories() {
        return managementService.listAll();
    }

    @GetMapping("/{owner}/{repo}/status")
    @Operation(summary = "Get index status and chunk count for a repository")
    public IndexedRepositoryStatus getRepositoryStatus(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam(required = false) String branch
    ) {
        return managementService.getStatus(owner, repo, branch);
    }

    @DeleteMapping("/{owner}/{repo}")
    @Operation(summary = "Delete an indexed repository and its stored chunks")
    public ResponseEntity<Void> deleteRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam(required = false) String branch
    ) {
        managementService.delete(owner, repo, branch);
        return ResponseEntity.noContent().build();
    }
}
