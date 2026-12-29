package com.repoinsight.management;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.repoinsight.rag.RepositoryNotIndexedException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IndexedRepositoryManagementController.class)
class IndexedRepositoryManagementControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IndexedRepositoryManagementService managementService;

    @Test
    void listIndexedRepositoriesReturnsStatusList() throws Exception {
        IndexedRepositoryStatus status = new IndexedRepositoryStatus(
                "octocat/Hello-World", "main", "Java", 10, 2,
                "https://github.com/octocat/Hello-World", 8L, Instant.now()
        );
        when(managementService.listAll()).thenReturn(List.of(status));

        mockMvc.perform(get("/api/v1/repositories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$[0].chunkCount").value(8));
    }

    @Test
    void getRepositoryStatusReturnsSingleStatus() throws Exception {
        IndexedRepositoryStatus status = new IndexedRepositoryStatus(
                "octocat/Hello-World", "main", "Java", 10, 2,
                "https://github.com/octocat/Hello-World", 8L, Instant.now()
        );
        when(managementService.getStatus("octocat", "Hello-World", null)).thenReturn(status);

        mockMvc.perform(get("/api/v1/repositories/octocat/Hello-World/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.chunkCount").value(8));
    }

    @Test
    void deleteRepositoryReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/api/v1/repositories/octocat/Hello-World"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteRepositoryReturnsNotFoundWhenUnindexed() throws Exception {
        doThrow(new RepositoryNotIndexedException("unknown/repo"))
                .when(managementService).delete("unknown", "repo", null);

        mockMvc.perform(delete("/api/v1/repositories/unknown/repo"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Repository Not Indexed"));
    }
}
