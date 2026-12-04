package com.repoinsight.ai;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.repoinsight.github.RepositoryFileResponse;
import com.repoinsight.github.RepositoryService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CodeAnalysisServiceTest {

    @Mock
    private RepositoryService repositoryService;

    @Mock
    private OmniRouteClient omniRouteClient;

    @InjectMocks
    private CodeAnalysisService codeAnalysisService;

    @Test
    void analyzeFileUsesDefaultQuestionWhenOmitted() {
        when(repositoryService.getFileContent("octocat", "Hello-World", "Main.java", "main"))
                .thenReturn(new RepositoryFileResponse("octocat", "Hello-World", "Main.java", "main", "class Main {}"));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");
        when(omniRouteClient.chat(anyString(), contains("class Main {}")))
                .thenReturn("Defines an empty Main class.");

        CodeAnalysisResponse response = codeAnalysisService.analyzeFile(
                "octocat",
                "Hello-World",
                new CodeAnalysisRequest("Main.java", "main", null)
        );

        assertThat(response.repository()).isEqualTo("octocat/Hello-World");
        assertThat(response.path()).isEqualTo("Main.java");
        assertThat(response.model()).isEqualTo("gemini-2.5-flash");
        assertThat(response.question()).isEqualTo(CodeAnalysisService.DEFAULT_QUESTION);
        assertThat(response.analysis()).isEqualTo("Defines an empty Main class.");
        verify(omniRouteClient).chat(anyString(), contains(CodeAnalysisService.DEFAULT_QUESTION));
    }

    @Test
    void analyzeFileUsesCustomQuestionWhenProvided() {
        when(repositoryService.getFileContent("octocat", "Hello-World", "App.java", null))
                .thenReturn(new RepositoryFileResponse("octocat", "Hello-World", "App.java", null, "void run() {}"));
        when(omniRouteClient.getConfiguredModel()).thenReturn("gemini-2.5-flash");
        when(omniRouteClient.chat(anyString(), contains("Are there concurrency issues?")))
                .thenReturn("No concurrency issues found.");

        CodeAnalysisResponse response = codeAnalysisService.analyzeFile(
                "octocat",
                "Hello-World",
                new CodeAnalysisRequest("App.java", null, "Are there concurrency issues?")
        );

        assertThat(response.question()).isEqualTo("Are there concurrency issues?");
        assertThat(response.analysis()).isEqualTo("No concurrency issues found.");
    }
}
