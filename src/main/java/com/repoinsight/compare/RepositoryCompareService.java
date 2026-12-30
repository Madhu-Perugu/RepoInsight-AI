package com.repoinsight.compare;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.github.GitHubClient;
import com.repoinsight.github.GitHubCompareResponse;
import com.repoinsight.github.GitHubPullRequestFile;
import com.repoinsight.history.AnalysisHistoryStore;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Compares two branches, tags, or commits via GitHub and summarizes changes with OmniRoute/Gemini.
 */
@Service
public class RepositoryCompareService {

    private static final String SYSTEM_PROMPT = """
            You are RepoInsight AI, a principal software engineer generating release changelogs and risk assessments.
            Base every point strictly on the provided commits and diff patches.
            Provide:
            1. Changelog Summary
            2. Breaking Changes & Risks
            3. Notable Code Changes
            """;

    private final GitHubClient gitHubClient;
    private final OmniRouteClient omniRouteClient;
    private final AnalysisHistoryStore historyStore;

    public RepositoryCompareService(
            GitHubClient gitHubClient,
            OmniRouteClient omniRouteClient,
            AnalysisHistoryStore historyStore
    ) {
        this.gitHubClient = gitHubClient;
        this.omniRouteClient = omniRouteClient;
        this.historyStore = historyStore;
    }

    public RepositoryCompareResponse compare(String owner, String repo, RepositoryCompareRequest request) {
        String fullName = owner + "/" + repo;
        GitHubCompareResponse comparison = gitHubClient.fetchComparison(
                owner, repo, request.base().trim(), request.head().trim()
        );

        List<GitHubPullRequestFile> files = comparison.files() == null
                ? List.of()
                : comparison.files().stream()
                        .limit(request.effectiveMaxFiles())
                        .toList();

        List<String> fileNames = files.stream()
                .map(GitHubPullRequestFile::filename)
                .toList();

        String model = omniRouteClient.getConfiguredModel();
        if (comparison.totalCommits() == 0 && files.isEmpty()) {
            return new RepositoryCompareResponse(
                    fullName,
                    request.base(),
                    request.head(),
                    comparison.status(),
                    comparison.aheadBy(),
                    comparison.behindBy(),
                    comparison.totalCommits(),
                    comparison.htmlUrl(),
                    model,
                    fileNames,
                    "No differences found between '" + request.base() + "' and '" + request.head() + "'.",
                    Instant.now()
            );
        }

        String commitList = comparison.commits() == null
                ? "(none)"
                : comparison.commits().stream()
                        .limit(30)
                        .map(c -> "- " + (c.commit() != null ? c.commit().message().lines().findFirst().orElse("") : ""))
                        .collect(Collectors.joining("\n"));

        String diffs = files.stream()
                .filter(f -> f.patch() != null && !f.patch().isBlank())
                .map(f -> """
                        ### File: %s (%s, +%d/-%d)
                        ```diff
                        %s
                        ```
                        """.formatted(f.filename(), f.status(), f.additions(), f.deletions(), f.patch()))
                .collect(Collectors.joining("\n"));

        String userPrompt = """
                Repository: %s
                Comparison: %s ... %s (status: %s, aheadBy: %d, totalCommits: %d)

                Commits:
                %s

                Diffs:
                %s
                """.formatted(
                fullName,
                request.base(),
                request.head(),
                comparison.status(),
                comparison.aheadBy(),
                comparison.totalCommits(),
                commitList,
                diffs.isBlank() ? "(no text patches)" : diffs
        );

        String summary = omniRouteClient.chat(SYSTEM_PROMPT, userPrompt);

        if (historyStore != null) {
            historyStore.record(
                    "COMPARE",
                    fullName,
                    request.base() + "..." + request.head(),
                    model,
                    "Compare " + request.base() + "..." + request.head(),
                    summary
            );
        }

        return new RepositoryCompareResponse(
                fullName,
                request.base(),
                request.head(),
                comparison.status(),
                comparison.aheadBy(),
                comparison.behindBy(),
                comparison.totalCommits(),
                comparison.htmlUrl(),
                model,
                fileNames,
                summary,
                Instant.now()
        );
    }
}
