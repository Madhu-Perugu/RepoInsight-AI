package com.repoinsight.rag;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.history.AnalysisHistoryStore;
import com.repoinsight.persistence.CodeChunk;
import com.repoinsight.persistence.CodeChunkStore;
import com.repoinsight.persistence.IndexedRepository;
import com.repoinsight.persistence.IndexedRepositoryStore;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

/**
 * Provides semantic code search and Retrieval-Augmented Generation (RAG) Q&A
 * over indexed GitHub repositories.
 */
@Service
public class RepositoryQaService {

    private static final String SYSTEM_PROMPT = """
            You are RepoInsight AI, a senior software architect.
            Answer the user's question about the repository strictly using the provided code snippets.
            Cite file paths when referencing specific classes or behavior.
            If the provided snippets do not contain enough information, state that clearly.
            """;

    private final IndexedRepositoryStore repositoryStore;
    private final CodeChunkStore codeChunkStore;
    private final OmniRouteClient omniRouteClient;
    private final AnalysisHistoryStore historyStore;

    public RepositoryQaService(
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

    public List<CodeReference> search(String owner, String repo, String query, int topK) {
        return search(owner, repo, query, topK, null);
    }

    public List<CodeReference> search(String owner, String repo, String query, int topK, String branch) {
        int clampedTopK = topK <= 0
                ? RepositoryQuestionRequest.DEFAULT_TOP_K
                : Math.min(topK, RepositoryQuestionRequest.MAX_TOP_K);
        return findRelevantReferences(owner, repo, query, clampedTopK, branch);
    }

    public RepositoryQuestionResponse ask(String owner, String repo, RepositoryQuestionRequest request) {
        String fullName = owner + "/" + repo;
        List<CodeReference> references = findRelevantReferences(
                owner,
                repo,
                request.question(),
                request.effectiveTopK(),
                request.branch()
        );

        if (references.isEmpty()) {
            return new RepositoryQuestionResponse(
                    fullName,
                    request.question(),
                    omniRouteClient.getConfiguredModel(),
                    "No indexed code chunks with embeddings were found for '" + fullName
                            + "'. Re-index the repository with generateEmbeddings=true.",
                    references
            );
        }

        String context = references.stream()
                .map(ref -> """
                        ### File: %s (chunk %d, similarity: %.4f)
                        ```
                        %s
                        ```
                        """.formatted(
                        ref.filePath(),
                        ref.chunkIndex(),
                        ref.similarity() != null ? ref.similarity() : 0.0,
                        ref.content()
                ))
                .collect(Collectors.joining("\n"));

        String userPrompt = """
                Repository: %s
                Question: %s

                Relevant Code Snippets:
                %s
                """.formatted(fullName, request.question(), context);

        String answer = omniRouteClient.chat(SYSTEM_PROMPT, userPrompt);
        String model = omniRouteClient.getConfiguredModel();

        if (historyStore != null) {
            historyStore.record("RAG_QA", fullName, request.branch(), model, request.question(), answer);
        }

        return new RepositoryQuestionResponse(
                fullName,
                request.question(),
                model,
                answer,
                references
        );
    }

    public SseEmitter askStream(String owner, String repo, RepositoryQuestionRequest request) {
        SseEmitter emitter = new SseEmitter(120_000L);
        String fullName = owner + "/" + repo;

        Thread.startVirtualThread(() -> {
            try {
                List<CodeReference> references = findRelevantReferences(
                        owner,
                        repo,
                        request.question(),
                        request.effectiveTopK(),
                        request.branch()
                );
                emitter.send(SseEmitter.event().name("references").data(references));

                if (references.isEmpty()) {
                    emitter.send(SseEmitter.event().name("token").data(
                            "No indexed code chunks with embeddings were found for '" + fullName
                                    + "'. Re-index the repository with generateEmbeddings=true."
                    ));
                    emitter.send(SseEmitter.event().name("done").data(""));
                    emitter.complete();
                    return;
                }

                String userPrompt = buildUserPrompt(fullName, request.question(), references);
                omniRouteClient.streamChat(SYSTEM_PROMPT, userPrompt, token -> {
                    try {
                        emitter.send(SseEmitter.event().name("token").data(token));
                    } catch (IOException ex) {
                        throw new RuntimeException(ex);
                    }
                });
                emitter.send(SseEmitter.event().name("done").data(""));
                emitter.complete();
            } catch (Exception ex) {
                emitter.completeWithError(ex);
            }
        });

        return emitter;
    }

    private String buildUserPrompt(String fullName, String question, List<CodeReference> references) {
        String context = references.stream()
                .map(ref -> """
                        ### File: %s (chunk %d, similarity: %.4f)
                        ```
                        %s
                        ```
                        """.formatted(
                        ref.filePath(),
                        ref.chunkIndex(),
                        ref.similarity() != null ? ref.similarity() : 0.0,
                        ref.content()
                ))
                .collect(Collectors.joining("\n"));

        return """
                Repository: %s
                Question: %s

                Relevant Code Snippets:
                %s
                """.formatted(fullName, question, context);
    }

    private List<CodeReference> findRelevantReferences(
            String owner,
            String repo,
            String query,
            int topK,
            String branch
    ) {
        String fullName = owner + "/" + repo;
        IndexedRepository indexedRepo = repositoryStore.findByFullNameAndBranch(fullName, branch)
                .orElseThrow(() -> new RepositoryNotIndexedException(fullName));

        float[] queryEmbedding = omniRouteClient.embed(query);
        List<CodeChunk> chunks = codeChunkStore.findSimilarChunks(indexedRepo.id(), queryEmbedding, topK);

        return chunks.stream()
                .map(chunk -> new CodeReference(
                        chunk.filePath(),
                        chunk.chunkIndex(),
                        chunk.similarity(),
                        chunk.content()
                ))
                .toList();
    }
}
