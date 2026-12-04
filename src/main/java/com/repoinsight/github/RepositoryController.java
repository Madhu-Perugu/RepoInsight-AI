package com.repoinsight.github;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoints for inspecting GitHub repository metadata, file trees, and file contents.
 */
@RestController
@RequestMapping("/api/v1/repositories")
public class RepositoryController {

    private final RepositoryService repositoryService;

    public RepositoryController(RepositoryService repositoryService) {
        this.repositoryService = repositoryService;
    }

    @GetMapping("/{owner}/{repo}")
    public RepositorySummary getRepository(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam(required = false) String branch
    ) {
        return repositoryService.getRepositorySummary(owner, repo, branch);
    }

    @GetMapping("/{owner}/{repo}/files")
    public RepositoryFileResponse getFile(
            @PathVariable String owner,
            @PathVariable String repo,
            @RequestParam String path,
            @RequestParam(required = false) String ref
    ) {
        return repositoryService.getFileContent(owner, repo, path, ref);
    }
}
