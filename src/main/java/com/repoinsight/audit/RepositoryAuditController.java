package com.repoinsight.audit;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for generating repository-wide architecture, bug, and improvement reports.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}/audit")
@Tag(name = "Repository Audit", description = "Repository-wide architecture, bug, and improvement reports")
public class RepositoryAuditController {

    private final RepositoryAuditService auditService;

    public RepositoryAuditController(RepositoryAuditService auditService) {
        this.auditService = auditService;
    }

    @PostMapping
    @Operation(summary = "Generate a repository-wide AI audit report")
    public RepositoryAuditResponse auditRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestBody(required = false) RepositoryAuditRequest request
    ) {
        return auditService.audit(owner, repo, request);
    }
}
