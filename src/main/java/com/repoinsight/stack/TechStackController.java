package com.repoinsight.stack;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for inspecting a repository's detected tech stack and dependencies.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}/stack")
@Tag(name = "Tech-Stack Analyzer", description = "Detect ecosystems and parse manifest dependencies")
public class TechStackController {

    private final TechStackService techStackService;

    public TechStackController(TechStackService techStackService) {
        this.techStackService = techStackService;
    }

    @GetMapping
    @Operation(summary = "Analyze repository tech stack and dependencies")
    public TechStackReport getTechStack(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam(required = false) String branch
    ) {
        return techStackService.analyzeStack(owner, repo, branch);
    }
}
