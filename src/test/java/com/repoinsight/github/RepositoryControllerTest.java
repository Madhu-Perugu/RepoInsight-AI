package com.repoinsight.github;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.HttpStatus;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RepositoryController.class)
class RepositoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryService repositoryService;

    @Test
    void getRepositoryReturnsSummary() throws Exception {
        RepositorySummary summary = new RepositorySummary(
                "octocat/Hello-World",
                "Demo repo",
                "main",
                "main",
                "Java",
                100,
                25,
                "https://github.com/octocat/Hello-World",
                false,
                2,
                List.of("README.md", "pom.xml")
        );

        when(repositoryService.getRepositorySummary("octocat", "Hello-World", null))
                .thenReturn(summary);

        mockMvc.perform(get("/api/v1/repositories/octocat/Hello-World"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.branch").value("main"))
                .andExpect(jsonPath("$.fileCount").value(2))
                .andExpect(jsonPath("$.files[0]").value("README.md"));
    }

    @Test
    void getRepositoryMapsGitHubApiExceptionToProblemDetail() throws Exception {
        when(repositoryService.getRepositorySummary("unknown", "missing", null))
                .thenThrow(new GitHubApiException(HttpStatus.NOT_FOUND, "GitHub API request failed with status 404 NOT_FOUND"));

        mockMvc.perform(get("/api/v1/repositories/unknown/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("GitHub API Error"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void getFileReturnsFileContent() throws Exception {
        RepositoryFileResponse fileResponse = new RepositoryFileResponse(
                "octocat",
                "Hello-World",
                "README.md",
                null,
                "# Hello World"
        );

        when(repositoryService.getFileContent("octocat", "Hello-World", "README.md", null))
                .thenReturn(fileResponse);

        mockMvc.perform(get("/api/v1/repositories/octocat/Hello-World/files")
                        .param("path", "README.md"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.path").value("README.md"))
                .andExpect(jsonPath("$.content").value("# Hello World"));
    }
}
