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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ingests a GitHub repository's source files, splits them into chunks,
 * optionally generates embeddings via OmniRoute, and persists them in PostgreSQL.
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

        codeChunkStore.deleteByRepositoryId(savedRepo.id());

        GitHubTreeResponse tree = gitHubClient.fetchRepositoryTree(owner, repo, targetBranch);
        List<String> targetFiles = tree.tree() == null
                ? List.of()
                : tree.tree().stream()
                        .filter(entry -> "blob".equals(entry.type()))
                        .map(GitHubTreeEntry::path)
                        .filter(sourceFileFilter::isIndexable)
                        .limit(effectiveRequest.effectiveMaxFiles())
                        .toList();

        boolean generateEmbeddings = effectiveRequest.shouldGenerateEmbeddings();
        int chunksStored = 0;

        for (String path : targetFiles) {
            String content = gitHubClient.fetchFileContent(owner, repo, path, targetBranch);
            List<String> chunks = codeChunker.chunk(path, content);
            for (int i = 0; i < chunks.size(); i++) {
                String chunkText = chunks.get(i);
                float[] embedding = generateEmbeddings ? omniRouteClient.embed(chunkText) : null;
                codeChunkStore.saveChunk(savedRepo.id(), path, i, chunkText, embedding);
                chunksStored++;
            }
        }

        return new IndexingResult(
                savedRepo.fullName(),
                targetBranch,
                targetFiles.size(),
                chunksStored,
                generateEmbeddings,
                now
        );
    }
}
