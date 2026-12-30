package com.repoinsight.compare;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for comparing two branches, tags, or commits with an AI changelog summary.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}/compare")
@Tag(name = "Branch & Release Comparison", description = "Compare Git refs and generate AI changelogs")
public class RepositoryCompareController {

    private final RepositoryCompareService compareService;

    public RepositoryCompareController(RepositoryCompareService compareService) {
        this.compareService = compareService;
    }

    @PostMapping
    @Operation(summary = "Compare two branches, tags, or commits and summarize changes")
    public RepositoryCompareResponse compare(
            @PathVariable String owner,
            @PathVariable String repo,
            @Valid @RequestBody RepositoryCompareRequest request
    ) {
        return compareService.compare(owner, repo, request);
    }
}
