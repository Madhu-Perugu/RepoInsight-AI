package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryIndexingServiceTest {

    @Mock
    private GitHubClient gitHubClient;

    @Mock
    private OmniRouteClient omniRouteClient;

    @Mock
    private IndexedRepositoryStore repositoryStore;

    @Mock
    private CodeChunkStore codeChunkStore;

    private RepositoryIndexingService service;

    @BeforeEach
    void setUp() {
        service = new RepositoryIndexingService(
                gitHubClient,
                new SourceFileFilter(),
                new CodeChunker(),
                omniRouteClient,
                repositoryStore,
                codeChunkStore
        );
    }

    @Test
    void indexRepositoryFiltersFilesChunksAndGeneratesEmbeddings() {
        when(gitHubClient.fetchRepository("octocat", "Hello-World"))
                .thenReturn(new GitHubRepositoryResponse(
                        "octocat/Hello-World", "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World"
                ));
        when(repositoryStore.upsert(any())).thenReturn(new IndexedRepository(
                1L, "octocat", "Hello-World", "octocat/Hello-World", "Demo", "main", "Java",
                10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        ));
        when(gitHubClient.fetchRepositoryTree("octocat", "Hello-World", "main"))
                .thenReturn(new GitHubTreeResponse("sha1", false, List.of(
                        new GitHubTreeEntry("src/Main.java", "blob", 50L, "s1"),
                        new GitHubTreeEntry("logo.png", "blob", 1200L, "s2"),
                        new GitHubTreeEntry("src", "tree", null, "s3")
                )));
        when(gitHubClient.fetchFileContent("octocat", "Hello-World", "src/Main.java", "main"))
                .thenReturn("public class Main {}");
        when(omniRouteClient.embed("public class Main {}"))
                .thenReturn(new float[] {0.1f, 0.2f});

        IndexingResult result = service.indexRepository("octocat", "Hello-World", null);

        assertThat(result.repository()).isEqualTo("octocat/Hello-World");
        assertThat(result.branch()).isEqualTo("main");
        assertThat(result.filesProcessed()).isEqualTo(1);
        assertThat(result.filesSkipped()).isZero();
        assertThat(result.chunksStored()).isEqualTo(1);
        assertThat(result.embeddingsGenerated()).isTrue();
        verify(codeChunkStore).saveChunk(eq(1L), eq("src/Main.java"), eq(0), eq("public class Main {}"), any(float[].class), eq("s1"));
    }

    @Test
    void indexRepositorySkipsUnchangedFilesAndDeletesRemovedFiles() {
        when(gitHubClient.fetchRepository("octocat", "Hello-World"))
                .thenReturn(new GitHubRepositoryResponse(
                        "octocat/Hello-World", "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World"
                ));
        when(repositoryStore.upsert(any())).thenReturn(new IndexedRepository(
                3L, "octocat", "Hello-World", "octocat/Hello-World", "Demo", "main", "Java",
                10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        ));
        when(codeChunkStore.findFileShasByRepositoryId(3L)).thenReturn(Map.of(
                "src/Unchanged.java", "sha-same",
                "src/Deleted.java", "sha-old"
        ));
        when(gitHubClient.fetchRepositoryTree("octocat", "Hello-World", "main"))
                .thenReturn(new GitHubTreeResponse("sha1", false, List.of(
                        new GitHubTreeEntry("src/Unchanged.java", "blob", 50L, "sha-same"),
                        new GitHubTreeEntry("src/Updated.java", "blob", 60L, "sha-new")
                )));
        when(gitHubClient.fetchFileContent("octocat", "Hello-World", "src/Updated.java", "main"))
                .thenReturn("class Updated {}");

        IndexingResult result = service.indexRepository(
                "octocat", "Hello-World", new IndexingRequest(null, 10, false)
        );

        assertThat(result.filesProcessed()).isEqualTo(1);
        assertThat(result.filesSkipped()).isEqualTo(1);
        verify(codeChunkStore).deleteByRepositoryIdAndFilePath(3L, "src/Deleted.java");
        verify(gitHubClient, never()).fetchFileContent("octocat", "Hello-World", "src/Unchanged.java", "main");
        verify(codeChunkStore).saveChunk(3L, "src/Updated.java", 0, "class Updated {}", null, "sha-new");
    }

    @Test
    void indexRepositorySkipsEmbeddingsWhenDisabled() {
        when(gitHubClient.fetchRepository("octocat", "Hello-World"))
                .thenReturn(new GitHubRepositoryResponse(
                        "octocat/Hello-World", "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World"
                ));
        when(repositoryStore.upsert(any())).thenReturn(new IndexedRepository(
                2L, "octocat", "Hello-World", "octocat/Hello-World", "Demo", "main", "Java",
                10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        ));
        when(gitHubClient.fetchRepositoryTree("octocat", "Hello-World", "main"))
                .thenReturn(new GitHubTreeResponse("sha1", false, List.of(
                        new GitHubTreeEntry("README.md", "blob", 20L, "s1")
                )));
        when(gitHubClient.fetchFileContent("octocat", "Hello-World", "README.md", "main"))
                .thenReturn("# Hello");

        IndexingResult result = service.indexRepository(
                "octocat", "Hello-World", new IndexingRequest(null, 10, false)
        );

        assertThat(result.embeddingsGenerated()).isFalse();
        assertThat(result.chunksStored()).isEqualTo(1);
        verify(omniRouteClient, never()).embed(anyString());
        verify(codeChunkStore).saveChunk(anyLong(), anyString(), anyInt(), anyString(), eq(null), eq("s1"));
    }
}
