package com.repoinsight.review;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.github.GitHubClient;
import com.repoinsight.github.GitHubPullRequestFile;
import com.repoinsight.github.GitHubPullRequestResponse;
import com.repoinsight.history.AnalysisHistoryStore;
import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Fetches GitHub Pull Request metadata and unified diffs and generates
 * an AI code review via OmniRoute / Gemini.
 */
@Service
public class PullRequestReviewService {

    private static final String SYSTEM_PROMPT = """
            You are RepoInsight AI, a senior software engineer reviewing a GitHub Pull Request.
            Base every comment strictly on the provided diff patches and PR context.
            Provide a structured review with:
            1. Summary of Changes
            2. Potential Bugs & Edge Cases
            3. Code Quality & Improvement Suggestions
            """;

    private final GitHubClient gitHubClient;
    private final OmniRouteClient omniRouteClient;
    private final AnalysisHistoryStore historyStore;

    public PullRequestReviewService(
            GitHubClient gitHubClient,
            OmniRouteClient omniRouteClient,
            AnalysisHistoryStore historyStore
    ) {
        this.gitHubClient = gitHubClient;
        this.omniRouteClient = omniRouteClient;
        this.historyStore = historyStore;
    }

    public PullRequestReviewResponse reviewPullRequest(
            String owner,
            String repo,
            int pullNumber,
            PullRequestReviewRequest request
    ) {
        PullRequestReviewRequest effectiveRequest =
                request != null ? request : new PullRequestReviewRequest(null, null);

        GitHubPullRequestResponse pr = gitHubClient.fetchPullRequest(owner, repo, pullNumber);
        List<GitHubPullRequestFile> allFiles = gitHubClient.fetchPullRequestFiles(owner, repo, pullNumber);

        List<GitHubPullRequestFile> reviewableFiles = allFiles.stream()
                .filter(file -> file.patch() != null && !file.patch().isBlank())
                .limit(effectiveRequest.effectiveMaxFiles())
                .toList();

        String fullName = owner + "/" + repo;
        if (reviewableFiles.isEmpty()) {
            return new PullRequestReviewResponse(
                    fullName,
                    pr.number(),
                    pr.title(),
                    pr.state(),
                    pr.htmlUrl(),
                    omniRouteClient.getConfiguredModel(),
                    0,
                    List.of(),
                    "No text diff patches were available to review for PR #" + pullNumber + ".",
                    Instant.now()
            );
        }

        List<String> reviewedFilenames = reviewableFiles.stream()
                .map(GitHubPullRequestFile::filename)
                .toList();

        String diffs = reviewableFiles.stream()
                .map(file -> """
                        ### File: %s (%s, +%d/-%d)
                        ```diff
                        %s
                        ```
                        """.formatted(
                        file.filename(),
                        file.status(),
                        file.additions(),
                        file.deletions(),
                        file.patch()
                ))
                .collect(Collectors.joining("\n"));

        String focusLine = (effectiveRequest.focus() != null && !effectiveRequest.focus().isBlank())
                ? "Special Focus: " + effectiveRequest.focus().trim()
                : "Special Focus: General correctness, edge cases, and maintainability";

        String userPrompt = """
                Repository: %s
                Pull Request #%d: %s
                Description: %s
                %s

                Diffs:
                %s
                """.formatted(
                fullName,
                pr.number(),
                pr.title(),
                pr.body() != null && !pr.body().isBlank() ? pr.body() : "(none)",
                focusLine,
                diffs
        );

        String review = omniRouteClient.chat(SYSTEM_PROMPT, userPrompt);
        String model = omniRouteClient.getConfiguredModel();

        if (historyStore != null) {
            historyStore.record("PR_REVIEW", fullName, "PR #" + pr.number(), model, pr.title(), review);
        }

        return new PullRequestReviewResponse(
                fullName,
                pr.number(),
                pr.title(),
                pr.state(),
                pr.htmlUrl(),
                model,
                reviewableFiles.size(),
                reviewedFilenames,
                review,
                Instant.now()
        );
    }
}
