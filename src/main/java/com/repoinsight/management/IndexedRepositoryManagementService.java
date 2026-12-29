package com.repoinsight.management;

import com.repoinsight.persistence.CodeChunkStore;
import com.repoinsight.persistence.IndexedRepository;
import com.repoinsight.persistence.IndexedRepositoryStore;
import com.repoinsight.rag.RepositoryNotIndexedException;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Service for listing, inspecting, and deleting indexed GitHub repositories.
 */
@Service
public class IndexedRepositoryManagementService {

    private final IndexedRepositoryStore repositoryStore;
    private final CodeChunkStore codeChunkStore;

    public IndexedRepositoryManagementService(
            IndexedRepositoryStore repositoryStore,
            CodeChunkStore codeChunkStore
    ) {
        this.repositoryStore = repositoryStore;
        this.codeChunkStore = codeChunkStore;
    }

    public List<IndexedRepositoryStatus> listAll() {
        return repositoryStore.findAll().stream()
                .map(this::toStatus)
                .toList();
    }

    public IndexedRepositoryStatus getStatus(String owner, String repo) {
        return getStatus(owner, repo, null);
    }

    public IndexedRepositoryStatus getStatus(String owner, String repo, String branch) {
        String fullName = owner + "/" + repo;
        IndexedRepository indexed = repositoryStore.findByFullNameAndBranch(fullName, branch)
                .orElseThrow(() -> new RepositoryNotIndexedException(fullName));
        return toStatus(indexed);
    }

    public void delete(String owner, String repo) {
        delete(owner, repo, null);
    }

    public void delete(String owner, String repo, String branch) {
        String fullName = owner + "/" + repo;
        int deleted = repositoryStore.deleteByFullNameAndBranch(fullName, branch);
        if (deleted == 0) {
            throw new RepositoryNotIndexedException(fullName);
        }
    }

    private IndexedRepositoryStatus toStatus(IndexedRepository repo) {
        long chunkCount = codeChunkStore.countByRepositoryId(repo.id());
        return new IndexedRepositoryStatus(
                repo.fullName(),
                repo.defaultBranch(),
                repo.language(),
                repo.stars(),
                repo.forks(),
                repo.url(),
                chunkCount,
                repo.indexedAt()
        );
    }
}
