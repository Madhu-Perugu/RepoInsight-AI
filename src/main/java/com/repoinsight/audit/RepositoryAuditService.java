package com.repoinsight.audit;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.history.AnalysisHistoryStore;
import com.repoinsight.persistence.CodeChunk;
import com.repoinsight.persistence.CodeChunkStore;
import com.repoinsight.persistence.IndexedRepository;
import com.repoinsight.persistence.IndexedRepositoryStore;
import com.repoinsight.rag.RepositoryNotIndexedException;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/**
 * Generates repository-wide architecture, bug-detection, and improvement audit reports
 * from indexed code chunks.
 */
@Service
public class RepositoryAuditService {

    private static final String SYSTEM_PROMPT = """
            You are RepoInsight AI, a principal software architect conducting a repository audit.
            Base every finding strictly on the provided source code excerpts and cite exact file paths.
            Keep the report structured, concrete, and actionable.
            """;

    private final IndexedRepositoryStore repositoryStore;
    private final CodeChunkStore codeChunkStore;
    private final OmniRouteClient omniRouteClient;
    private final AnalysisHistoryStore historyStore;

    public RepositoryAuditService(
            IndexedRepositoryStore repositoryStore,
            CodeChunkStore codeChunkStore,
            OmniRouteClient omniRouteClient,
            AnalysisHistoryStore historyStore
    ) {
        this.repositoryStore = repositoryStore;
        this.codeChunkStore = codeChunkStore;
        this.omniRouteClient = omniRouteClient;
        this.historyStore = historyStore;
    }

    public RepositoryAuditResponse audit(String owner, String repo, RepositoryAuditRequest request) {
        String fullName = owner + "/" + repo;
        RepositoryAuditRequest effectiveRequest = request != null ? request : new RepositoryAuditRequest(null, null, null);
        IndexedRepository indexedRepo = repositoryStore.findByFullNameAndBranch(fullName, effectiveRequest.branch())
                .orElseThrow(() -> new RepositoryNotIndexedException(fullName));

        AuditFocus focus = effectiveRequest.effectiveFocus();
        int maxChunks = effectiveRequest.effectiveMaxChunks();

        List<CodeChunk> allChunks = codeChunkStore.findByRepositoryId(indexedRepo.id());
        if (allChunks.isEmpty()) {
            return new RepositoryAuditResponse(
                    fullName,
                    indexedRepo.language(),
                    indexedRepo.defaultBranch(),
                    focus,
                    omniRouteClient.getConfiguredModel(),
                    0,
                    List.of(),
                    "No indexed code chunks found for '" + fullName + "'. Run repository indexing first.",
                    Instant.now()
            );
        }

        List<CodeChunk> selectedChunks = selectRepresentativeChunks(allChunks, maxChunks);
        List<String> analyzedFiles = selectedChunks.stream()
                .map(CodeChunk::filePath)
                .distinct()
                .toList();

        String codeContext = selectedChunks.stream()
                .map(chunk -> """
                        ### File: %s (chunk %d)
                        ```
                        %s
                        ```
                        """.formatted(chunk.filePath(), chunk.chunkIndex(), chunk.content()))
                .collect(Collectors.joining("\n"));

        String userPrompt = """
                Repository: %s
                Primary Language: %s
                Default Branch: %s
                Audit Focus: %s

                Instructions:
                %s

                Source Excerpts:
                %s
                """.formatted(
                fullName,
                indexedRepo.language() != null ? indexedRepo.language() : "Unknown",
                indexedRepo.defaultBranch(),
                focus,
                focusInstructions(focus),
                codeContext
        );

        String report = omniRouteClient.chat(SYSTEM_PROMPT, userPrompt);
        String model = omniRouteClient.getConfiguredModel();

        if (historyStore != null) {
            historyStore.record("AUDIT", fullName, focus.name(), model, "Audit focus: " + focus, report);
        }

        return new RepositoryAuditResponse(
                fullName,
                indexedRepo.language(),
                indexedRepo.defaultBranch(),
                focus,
                model,
                selectedChunks.size(),
                analyzedFiles,
                report,
                Instant.now()
        );
    }

    static List<CodeChunk> selectRepresentativeChunks(List<CodeChunk> chunks, int maxChunks) {
        return chunks.stream()
                .sorted(Comparator.comparingInt(CodeChunk::chunkIndex).thenComparing(CodeChunk::filePath))
                .limit(maxChunks)
                .toList();
    }

    private static String focusInstructions(AuditFocus focus) {
        return switch (focus) {
            case ARCHITECTURE -> "Summarize the overall architecture, module boundaries, and key data flows.";
            case BUGS -> "Identify potential bugs, null/error-handling gaps, concurrency risks, and edge cases.";
            case IMPROVEMENTS -> "Suggest concrete refactoring, maintainability, performance, and testing improvements.";
            case FULL -> """
                    Provide a structured report with three sections:
                    1. Architecture Overview
                    2. Potential Bugs & Edge Cases
                    3. Concrete Code Improvement Suggestions
                    """;
        };
    }
}
