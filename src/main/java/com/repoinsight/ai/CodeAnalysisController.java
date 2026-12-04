package com.repoinsight.ai;

import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for AI-powered analysis of GitHub repository files.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}/analyze")
public class CodeAnalysisController {

    private final CodeAnalysisService codeAnalysisService;

    public CodeAnalysisController(CodeAnalysisService codeAnalysisService) {
        this.codeAnalysisService = codeAnalysisService;
    }

    @PostMapping
    public CodeAnalysisResponse analyzeFile(
            @PathVariable String owner,
            @PathVariable String repo,
            @Valid @RequestBody CodeAnalysisRequest request
    ) {
        return codeAnalysisService.analyzeFile(owner, repo, request);
    }
}
