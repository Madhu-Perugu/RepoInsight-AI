package com.repoinsight.ingestion;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.github.GitHubClient;
import com.repoinsight.github.GitHubRepositoryResponse;
import com.repoinsight.github.GitHubTreeEntry;
import com.repoinsight.github.GitHubTreeResponse;
import com.repoinsight.persistence.CodeChunkStore;
import com.repoinsight.persistence.IndexedRepository;
import com.repoinsight.persistence.IndexedRepositoryStore;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ingests a GitHub repository's source files incrementally by Git blob SHA,
 * splits modified/new files into chunks, optionally generates embeddings via OmniRoute,
 * and persists them in PostgreSQL.
 */
@Service
public class RepositoryIndexingService {

    private final GitHubClient gitHubClient;
    private final SourceFileFilter sourceFileFilter;
    private final CodeChunker codeChunker;
    private final OmniRouteClient omniRouteClient;
    private final IndexedRepositoryStore repositoryStore;
    private final CodeChunkStore codeChunkStore;

    public RepositoryIndexingService(
            GitHubClient gitHubClient,
            SourceFileFilter sourceFileFilter,
            CodeChunker codeChunker,
            OmniRouteClient omniRouteClient,
            IndexedRepositoryStore repositoryStore,
            CodeChunkStore codeChunkStore
    ) {
        this.gitHubClient = gitHubClient;
        this.sourceFileFilter = sourceFileFilter;
        this.codeChunker = codeChunker;
        this.omniRouteClient = omniRouteClient;
        this.repositoryStore = repositoryStore;
        this.codeChunkStore = codeChunkStore;
    }

    @Transactional
    public IndexingResult indexRepository(String owner, String repo, IndexingRequest request) {
        IndexingRequest effectiveRequest = request != null ? request : new IndexingRequest(null, null, null);
        GitHubRepositoryResponse metadata = gitHubClient.fetchRepository(owner, repo);
        String targetBranch = (effectiveRequest.branch() != null && !effectiveRequest.branch().isBlank())
                ? effectiveRequest.branch()
                : metadata.defaultBranch();

        Instant now = Instant.now();
        IndexedRepository savedRepo = repositoryStore.upsert(new IndexedRepository(
                null,
                owner,
                repo,
                metadata.fullName(),
                metadata.description(),
                targetBranch,
                metadata.language(),
                metadata.stargazersCount(),
                metadata.forksCount(),
                metadata.htmlUrl(),
                now
        ));

        GitHubTreeResponse tree = gitHubClient.fetchRepositoryTree(owner, repo, targetBranch);
        List<GitHubTreeEntry> targetEntries = tree.tree() == null
                ? List.of()
                : tree.tree().stream()
                        .filter(entry -> "blob".equals(entry.type()))
                        .filter(entry -> sourceFileFilter.isIndexable(entry.path()))
                        .limit(effectiveRequest.effectiveMaxFiles())
                        .toList();

        Set<String> targetPaths = targetEntries.stream()
                .map(GitHubTreeEntry::path)
                .collect(Collectors.toSet());

        Map<String, String> existingShas = codeChunkStore.findFileShasByRepositoryId(savedRepo.id());
        for (String existingPath : existingShas.keySet()) {
            if (!targetPaths.contains(existingPath)) {
                codeChunkStore.deleteByRepositoryIdAndFilePath(savedRepo.id(), existingPath);
            }
        }

        boolean generateEmbeddings = effectiveRequest.shouldGenerateEmbeddings();
        int filesProcessed = 0;
        int filesSkipped = 0;
        int chunksStored = 0;

        for (GitHubTreeEntry entry : targetEntries) {
            String path = entry.path();
            String sha = entry.sha();
            if (sha != null && sha.equals(existingShas.get(path))) {
                filesSkipped++;
                continue;
            }

            codeChunkStore.deleteByRepositoryIdAndFilePath(savedRepo.id(), path);
            String content = gitHubClient.fetchFileContent(owner, repo, path, targetBranch);
            List<String> chunks = codeChunker.chunk(path, content);
            for (int i = 0; i < chunks.size(); i++) {
                String chunkText = chunks.get(i);
                float[] embedding = generateEmbeddings ? omniRouteClient.embed(chunkText) : null;
                codeChunkStore.saveChunk(savedRepo.id(), path, i, chunkText, embedding, sha);
                chunksStored++;
            }
            filesProcessed++;
        }

        return new IndexingResult(
                savedRepo.fullName(),
                targetBranch,
                filesProcessed,
                filesSkipped,
                chunksStored,
                generateEmbeddings,
                now
        );
    }
}
