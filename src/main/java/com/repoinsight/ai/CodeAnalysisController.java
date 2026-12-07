package com.repoinsight.ai;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
@Tag(name = "AI Analysis", description = "On-demand AI file analysis via OmniRoute / Gemini")
public class CodeAnalysisController {

    private final CodeAnalysisService codeAnalysisService;

    public CodeAnalysisController(CodeAnalysisService codeAnalysisService) {
        this.codeAnalysisService = codeAnalysisService;
    }

    @PostMapping
    @Operation(summary = "Analyze a single repository file for bugs and improvements")
    public CodeAnalysisResponse analyzeFile(
            @PathVariable String owner,
            @PathVariable String repo,
            @Valid @RequestBody CodeAnalysisRequest request
    ) {
        return codeAnalysisService.analyzeFile(owner, repo, request);
    }
}
