package com.repoinsight.rag;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.persistence.CodeChunk;
import com.repoinsight.persistence.CodeChunkStore;
import com.repoinsight.persistence.IndexedRepository;
import com.repoinsight.persistence.IndexedRepositoryStore;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RepositoryQaServiceTest {

    @Mock
    private IndexedRepositoryStore repositoryStore;

    @Mock
    private CodeChunkStore codeChunkStore;

    @Mock
    private OmniRouteClient omniRouteClient;

    @InjectMocks
    private RepositoryQaService qaService;

    @Test
    void askRetrievesRelevantChunksAndCallsLlm() {
        IndexedRepository repo = new IndexedRepository(
                1L, "octocat", "Hello-World", "octocat/Hello-World",
                "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        );
        float[] queryVector = new float[] {0.5f, 0.5f};
        CodeChunk chunk = new CodeChunk(
                10L, 1L, "src/App.java", 0, "public class App {}", 0.92, Instant.now()
        );

        when(repositoryStore.findByFullNameAndBranch("octocat/Hello-World", null)).thenReturn(Optional.of(repo));
        when(omniRouteClient.embed("How does App start?")).thenReturn(queryVector);
        when(codeChunkStore.findSimilarChunks(1L, queryVector, 5)).thenReturn(List.of(chunk));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");
        when(omniRouteClient.chat(anyString(), contains("src/App.java")))
                .thenReturn("App is the entry point class.");

        RepositoryQuestionResponse response = qaService.ask(
                "octocat", "Hello-World", new RepositoryQuestionRequest("How does App start?", null)
        );

        assertThat(response.repository()).isEqualTo("octocat/Hello-World");
        assertThat(response.answer()).isEqualTo("App is the entry point class.");
        assertThat(response.references()).hasSize(1);
        assertThat(response.references().getFirst().filePath()).isEqualTo("src/App.java");
    }

    @Test
    void askThrowsWhenRepositoryIsNotIndexed() {
        when(repositoryStore.findByFullNameAndBranch("unknown/repo", null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> qaService.ask(
                "unknown", "repo", new RepositoryQuestionRequest("What is this?", 5)
        ))
                .isInstanceOf(RepositoryNotIndexedException.class)
                .hasMessageContaining("unknown/repo");

        verify(omniRouteClient, never()).chat(any(), any());
    }

    @Test
    void askSkipsLlmWhenNoEmbeddedChunksExist() {
        IndexedRepository repo = new IndexedRepository(
                2L, "octocat", "Hello-World", "octocat/Hello-World",
                "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        );
        float[] queryVector = new float[] {0.1f, 0.2f};

        when(repositoryStore.findByFullNameAndBranch("octocat/Hello-World", null)).thenReturn(Optional.of(repo));
        when(omniRouteClient.embed("Explain architecture")).thenReturn(queryVector);
        when(codeChunkStore.findSimilarChunks(eq(2L), eq(queryVector), eq(3))).thenReturn(List.of());
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");

        RepositoryQuestionResponse response = qaService.ask(
                "octocat", "Hello-World", new RepositoryQuestionRequest("Explain architecture", 3)
        );

        assertThat(response.references()).isEmpty();
        assertThat(response.answer()).contains("No indexed code chunks with embeddings");
        verify(omniRouteClient, never()).chat(any(), any());
    }
}
