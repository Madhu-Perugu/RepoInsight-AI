package com.repoinsight.audit;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.repoinsight.rag.RepositoryNotIndexedException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RepositoryAuditController.class)
class RepositoryAuditControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryAuditService auditService;

    @Test
    void auditRepositoryReturnsReportWithDefaultBody() throws Exception {
        RepositoryAuditResponse response = new RepositoryAuditResponse(
                "octocat/Hello-World",
                "Java",
                "main",
                AuditFocus.FULL,
                "gemini-2.5-flash",
                2,
                List.of("README.md", "src/Main.java"),
                "1. Architecture Overview...",
                Instant.now()
        );

        when(auditService.audit(eq("octocat"), eq("Hello-World"), any()))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/audit")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "focus": "FULL",
                                  "maxChunks": 10
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repository").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.focus").value("FULL"))
                .andExpect(jsonPath("$.chunksAnalyzed").value(2))
                .andExpect(jsonPath("$.analyzedFiles[0]").value("README.md"));
    }

    @Test
    void auditRepositoryReturnsNotFoundWhenUnindexed() throws Exception {
        when(auditService.audit(eq("unknown"), eq("repo"), any()))
                .thenThrow(new RepositoryNotIndexedException("unknown/repo"));

        mockMvc.perform(post("/api/v1/repositories/unknown/repo/audit"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Repository Not Indexed"))
                .andExpect(jsonPath("$.status").value(404));
    }
}
