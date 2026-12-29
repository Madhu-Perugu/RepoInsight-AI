package com.repoinsight.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.ai.OmniRouteClient;
import com.repoinsight.persistence.CodeChunk;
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
class RepositoryAuditServiceTest {

    @Mock
    private IndexedRepositoryStore repositoryStore;

    @Mock
    private CodeChunkStore codeChunkStore;

    @Mock
    private OmniRouteClient omniRouteClient;

    @InjectMocks
    private RepositoryAuditService auditService;

    @Test
    void auditGeneratesReportAcrossRepresentativeChunks() {
        IndexedRepository repo = new IndexedRepository(
                1L, "octocat", "Hello-World", "octocat/Hello-World",
                "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        );
        List<CodeChunk> chunks = List.of(
                new CodeChunk(1L, 1L, "A.java", 0, "class A {}", null, Instant.now()),
                new CodeChunk(2L, 1L, "A.java", 1, "void helper() {}", null, Instant.now()),
                new CodeChunk(3L, 1L, "B.java", 0, "class B {}", null, Instant.now())
        );

        when(repositoryStore.findByFullNameAndBranch("octocat/Hello-World", null)).thenReturn(Optional.of(repo));
        when(codeChunkStore.findByRepositoryId(1L)).thenReturn(chunks);
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");
        when(omniRouteClient.chat(anyString(), contains("Audit Focus: BUGS")))
                .thenReturn("No critical bugs found.");

        RepositoryAuditResponse response = auditService.audit(
                "octocat", "Hello-World", new RepositoryAuditRequest(AuditFocus.BUGS, 2)
        );

        assertThat(response.focus()).isEqualTo(AuditFocus.BUGS);
        assertThat(response.chunksAnalyzed()).isEqualTo(2);
        assertThat(response.analyzedFiles()).containsExactly("A.java", "B.java");
        assertThat(response.report()).isEqualTo("No critical bugs found.");
    }

    @Test
    void auditThrowsWhenRepositoryNotIndexed() {
        when(repositoryStore.findByFullNameAndBranch("unknown/repo", null)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> auditService.audit("unknown", "repo", null))
                .isInstanceOf(RepositoryNotIndexedException.class);
        verify(omniRouteClient, never()).chat(any(), any());
    }

    @Test
    void auditSkipsLlmWhenNoChunksStored() {
        IndexedRepository repo = new IndexedRepository(
                1L, "octocat", "Hello-World", "octocat/Hello-World",
                "Demo", "main", "Java", 10, 2, "https://github.com/octocat/Hello-World", Instant.now()
        );

        when(repositoryStore.findByFullNameAndBranch("octocat/Hello-World", null)).thenReturn(Optional.of(repo));
        when(codeChunkStore.findByRepositoryId(1L)).thenReturn(List.of());
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");

        RepositoryAuditResponse response = auditService.audit("octocat", "Hello-World", null);

        assertThat(response.chunksAnalyzed()).isZero();
        assertThat(response.analyzedFiles()).isEmpty();
        assertThat(response.report()).contains("No indexed code chunks found");
        verify(omniRouteClient, never()).chat(any(), any());
    }
}
