package com.repoinsight.ingestion;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(IndexingJobController.class)
class IndexingJobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AsyncIndexingService asyncIndexingService;

    @Test
    void listJobsReturnsAllJobs() throws Exception {
        IndexingJob job = new IndexingJob(
                "job-1", "octocat/Hello-World", "main", IndexingJobStatus.COMPLETED,
                new IndexingResult("octocat/Hello-World", "main", 1, 1, true, Instant.now()),
                null, Instant.now(), Instant.now(), Instant.now()
        );
        when(asyncIndexingService.listJobs()).thenReturn(List.of(job));

        mockMvc.perform(get("/api/v1/index-jobs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].jobId").value("job-1"))
                .andExpect(jsonPath("$[0].status").value("COMPLETED"));
    }

    @Test
    void getJobReturnsNotFoundForUnknownId() throws Exception {
        when(asyncIndexingService.getJob("unknown")).thenThrow(new IndexingJobNotFoundException("unknown"));

        mockMvc.perform(get("/api/v1/index-jobs/unknown"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Indexing Job Not Found"));
    }
}
