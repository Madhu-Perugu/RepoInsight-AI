package com.repoinsight.ai;

import com.repoinsight.github.RepositoryFileResponse;
import com.repoinsight.github.RepositoryService;
import org.springframework.stereotype.Service;

/**
 * Fetches repository source files from GitHub and sends them to OmniRoute/Gemini for analysis.
 */
@Service
public class CodeAnalysisService {

    static final String DEFAULT_QUESTION =
            "Explain what this file does, highlight any potential bugs or edge cases, "
                    + "and suggest concrete code improvements.";

    private static final String SYSTEM_PROMPT = """
            You are RepoInsight AI, a senior software engineer and code reviewer.
            Analyze the provided source file accurately based only on the code shown.
            Be concise, structured, and actionable.
            """;

    private final RepositoryService repositoryService;
    private final OmniRouteClient omniRouteClient;

    public CodeAnalysisService(RepositoryService repositoryService, OmniRouteClient omniRouteClient) {
        this.repositoryService = repositoryService;
        this.omniRouteClient = omniRouteClient;
    }

    public CodeAnalysisResponse analyzeFile(String owner, String repo, CodeAnalysisRequest request) {
        RepositoryFileResponse file = repositoryService.getFileContent(
                owner,
                repo,
                request.path(),
                request.ref()
        );

        String effectiveQuestion = (request.question() != null && !request.question().isBlank())
                ? request.question().trim()
                : DEFAULT_QUESTION;

        String userPrompt = """
                Repository: %s/%s
                File: %s
                Question: %s

                ```
                %s
                ```
                """.formatted(owner, repo, file.path(), effectiveQuestion, file.content());

        String analysis = omniRouteClient.chat(SYSTEM_PROMPT, userPrompt);

        return new CodeAnalysisResponse(
                owner + "/" + repo,
                file.path(),
                file.ref(),
                omniRouteClient.getConfiguredModel(),
                effectiveQuestion,
                analysis
        );
    }
}
