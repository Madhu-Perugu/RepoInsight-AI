package com.repoinsight.management;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for listing, checking status, and removing indexed repositories.
 */
@RestController
@RequestMapping("/api/v1/repositories")
public class IndexedRepositoryManagementController {

    private final IndexedRepositoryManagementService managementService;

    public IndexedRepositoryManagementController(IndexedRepositoryManagementService managementService) {
        this.managementService = managementService;
    }

    @GetMapping
    public List<IndexedRepositoryStatus> listIndexedRepositories() {
        return managementService.listAll();
    }

    @GetMapping("/{owner}/{repo}/status")
    public IndexedRepositoryStatus getRepositoryStatus(
            @PathVariable String owner,
            @PathVariable String repo
    ) {
        return managementService.getStatus(owner, repo);
    }

    @DeleteMapping("/{owner}/{repo}")
    public ResponseEntity<Void> deleteRepository(
            @PathVariable String owner,
            @PathVariable String repo
    ) {
        managementService.delete(owner, repo);
        return ResponseEntity.noContent().build();
    }
}
