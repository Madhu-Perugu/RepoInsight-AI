package com.repoinsight.github;

import com.repoinsight.common.CacheConfig;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * HTTP client for querying the GitHub REST API v3 using Spring's {@link RestClient}.
 */
@Component
public class GitHubClient {

    private static final String GITHUB_JSON_MEDIA_TYPE = "application/vnd.github+json";
    private static final String GITHUB_RAW_MEDIA_TYPE = "application/vnd.github.raw+json";
    private static final String GITHUB_API_VERSION = "2022-11-28";

    private final RestClient restClient;
    private final boolean tokenConfigured;

    public GitHubClient(RestClient.Builder builder, GitHubProperties properties) {
        this.tokenConfigured = properties.token() != null && !properties.token().isBlank();
        RestClient.Builder configured = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.ACCEPT, GITHUB_JSON_MEDIA_TYPE)
                .defaultHeader("X-GitHub-Api-Version", GITHUB_API_VERSION)
                .defaultHeader(HttpHeaders.USER_AGENT, "RepoInsight-AI")
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    throw new GitHubApiException(
                            response.getStatusCode(),
                            "GitHub API request failed with status " + response.getStatusCode()
                                    + " for " + request.getURI().getPath()
                    );
                });

        if (properties.token() != null && !properties.token().isBlank()) {
            configured.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.token().trim());
        }

        this.restClient = configured.build();
    }

    @Cacheable(cacheNames = CacheConfig.GITHUB_REPOS_CACHE, key = "#owner + '/' + #repo")
    public GitHubRepositoryResponse fetchRepository(String owner, String repo) {
        return restClient.get()
                .uri("/repos/{owner}/{repo}", owner, repo)
                .retrieve()
                .body(GitHubRepositoryResponse.class);
    }

    @Cacheable(cacheNames = CacheConfig.GITHUB_TREES_CACHE, key = "#owner + '/' + #repo + '@' + #branch")
    public GitHubTreeResponse fetchRepositoryTree(String owner, String repo, String branch) {
        return restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/git/trees/{branch}")
                        .queryParam("recursive", 1)
                        .build(owner, repo, branch))
                .retrieve()
                .body(GitHubTreeResponse.class);
    }

    @Cacheable(
            cacheNames = CacheConfig.GITHUB_FILES_CACHE,
            key = "#owner + '/' + #repo + ':' + #path + '@' + (#ref != null ? #ref : '')"
    )
    public String fetchFileContent(String owner, String repo, String path, String ref) {
        return restClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/repos/{owner}/{repo}/contents/{path}");
                    Optional.ofNullable(ref)
                            .filter(r -> !r.isBlank())
                            .ifPresent(r -> uriBuilder.queryParam("ref", r));
                    return uriBuilder.build(owner, repo, path);
                })
                .header(HttpHeaders.ACCEPT, GITHUB_RAW_MEDIA_TYPE)
                .retrieve()
                .body(String.class);
    }

    public GitHubPullRequestResponse fetchPullRequest(String owner, String repo, int pullNumber) {
        return restClient.get()
                .uri("/repos/{owner}/{repo}/pulls/{pullNumber}", owner, repo, pullNumber)
                .retrieve()
                .body(GitHubPullRequestResponse.class);
    }

    public List<GitHubPullRequestFile> fetchPullRequestFiles(String owner, String repo, int pullNumber) {
        List<GitHubPullRequestFile> files = restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/repos/{owner}/{repo}/pulls/{pullNumber}/files")
                        .queryParam("per_page", 100)
                        .build(owner, repo, pullNumber))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
        return files != null ? files : List.of();
    }

    public boolean hasToken() {
        return tokenConfigured;
    }

    public void postPullRequestComment(String owner, String repo, int pullNumber, String body) {
        restClient.post()
                .uri("/repos/{owner}/{repo}/issues/{pullNumber}/comments", owner, repo, pullNumber)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("body", body))
                .retrieve()
                .toBodilessEntity();
    }

    public GitHubCompareResponse fetchComparison(String owner, String repo, String base, String head) {
        return restClient.get()
                .uri("/repos/{owner}/{repo}/compare/{basehead}", owner, repo, base + "..." + head)
                .retrieve()
                .body(GitHubCompareResponse.class);
    }
}
