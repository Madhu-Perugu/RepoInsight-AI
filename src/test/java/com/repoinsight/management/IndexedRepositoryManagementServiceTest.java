package com.repoinsight.management;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.persistence.CodeChunkStore;
import com.repoinsight.persistence.IndexedRepository;
import com.repoinsight.persistence.IndexedRepositoryStore;
import com.repoinsight.rag.RepositoryNotIndexedException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class IndexedRepositoryManagementServiceTest {

    @Mock
    private IndexedRepositoryStore repositoryStore;

    @Mock
    private CodeChunkStore codeChunkStore;

    @InjectMocks
    private IndexedRepositoryManagementService service;

    @Test
    void listAllReturnsRepositoriesWithChunkCounts() {
        IndexedRepository repo = new IndexedRepository(
                1L, "octocat", "Hello-World", "octocat/Hello-World",
                "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        );
        when(repositoryStore.findAll()).thenReturn(List.of(repo));
        when(codeChunkStore.countByRepositoryId(1L)).thenReturn(12L);

        List<IndexedRepositoryStatus> results = service.listAll();

        assertThat(results).hasSize(1);
        assertThat(results.getFirst().fullName()).isEqualTo("octocat/Hello-World");
        assertThat(results.getFirst().chunkCount()).isEqualTo(12L);
    }

    @Test
    void getStatusThrowsWhenNotIndexed() {
        when(repositoryStore.findByFullNameAndBranch("unknown/repo", null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getStatus("unknown", "repo"))
                .isInstanceOf(RepositoryNotIndexedException.class);
    }

    @Test
    void deleteRemovesIndexedRepository() {
        when(repositoryStore.deleteByFullNameAndBranch("octocat/Hello-World", null)).thenReturn(1);

        service.delete("octocat", "Hello-World");

        verify(repositoryStore).deleteByFullNameAndBranch("octocat/Hello-World", null);
    }

    @Test
    void deleteThrowsWhenNotIndexed() {
        when(repositoryStore.deleteByFullNameAndBranch("unknown/repo", null)).thenReturn(0);

        assertThatThrownBy(() -> service.delete("unknown", "repo"))
                .isInstanceOf(RepositoryNotIndexedException.class);
    }
}
