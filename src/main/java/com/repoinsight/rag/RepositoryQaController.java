package com.repoinsight.rag;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * REST endpoints for semantic code search and repository-wide RAG Q&A.
 */
@RestController
@RequestMapping("/api/v1/repositories/{owner}/{repo}")
@Tag(name = "Semantic Search & RAG Q&A", description = "Vector similarity search and grounded repository Q&A")
public class RepositoryQaController {

    private final RepositoryQaService qaService;

    public RepositoryQaController(RepositoryQaService qaService) {
        this.qaService = qaService;
    }

    @PostMapping("/ask")
    @Operation(summary = "Ask a question about an indexed repository using RAG")
    public RepositoryQuestionResponse ask(
            @PathVariable String owner,
            @PathVariable String repo,
            @Valid @RequestBody RepositoryQuestionRequest request
    ) {
        return qaService.ask(owner, repo, request);
    }

    @PostMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Stream a RAG answer as Server-Sent Events (SSE)")
    public SseEmitter askStream(
            @PathVariable String owner,
            @PathVariable String repo,
            @Valid @RequestBody RepositoryQuestionRequest request
    ) {
        return qaService.askStream(owner, repo, request);
    }

    @GetMapping("/search")
    @Operation(summary = "Search indexed code chunks by semantic similarity")
    public List<CodeReference> search(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String query,
            @RequestParam(defaultValue = "5") int topK,
            @RequestParam(required = false) String branch
    ) {
        return qaService.search(owner, repo, query, topK, branch);
    }
}
