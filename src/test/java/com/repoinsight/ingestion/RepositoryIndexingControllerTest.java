package com.repoinsight.ingestion;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RepositoryIndexingController.class)
class RepositoryIndexingControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryIndexingService indexingService;

    @MockitoBean
    private AsyncIndexingService asyncIndexingService;

    @Test
    void indexRepositoryReturnsIndexingSummary() throws Exception {
        IndexingResult result = new IndexingResult(
                "octocat/Hello-World",
                "main",
                3,
                5,
                true,
                Instant.now()
        );

        when(indexingService.indexRepository(eq("octocat"), eq("Hello-World"), any()))
                .thenReturn(result);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/index")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "maxFiles": 25,
                                  "generateEmbeddings": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repository").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.filesProcessed").value(3))
                .andExpect(jsonPath("$.chunksStored").value(5))
                .andExpect(jsonPath("$.embeddingsGenerated").value(true));
    }

    @Test
    void indexRepositoryAsyncReturnsAcceptedWithJob() throws Exception {
        IndexingJob job = new IndexingJob(
                "job-123",
                "octocat/Hello-World",
                "main",
                IndexingJobStatus.QUEUED,
                null,
                null,
                Instant.now(),
                Instant.now(),
                null
        );

        when(asyncIndexingService.startIndexing(eq("octocat"), eq("Hello-World"), any()))
                .thenReturn(job);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/index/async"))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.jobId").value("job-123"))
                .andExpect(jsonPath("$.status").value("QUEUED"));
    }
}
