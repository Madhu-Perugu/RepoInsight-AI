package com.repoinsight.rag;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for semantic code search and repository-wide RAG Q&A.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}")
public class RepositoryQaController {

    private final RepositoryQaService qaService;

    public RepositoryQaController(RepositoryQaService qaService) {
        this.qaService = qaService;
    }

    @PostMapping("/ask")
    public RepositoryQuestionResponse ask(
            @PathVariable String owner,
            @PathVariable String repo,
            @Valid @RequestBody RepositoryQuestionRequest request
    ) {
        return qaService.ask(owner, repo, request);
    }

    @GetMapping("/search")
    public List<CodeReference> search(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int topK
    ) {
        return qaService.search(owner, repo, query, topK);
    }
}
