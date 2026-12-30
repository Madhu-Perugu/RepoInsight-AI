package com.repoinsight.compare;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(RepositoryCompareController.class)
class RepositoryCompareControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryCompareService compareService;

    @Test
    void compareReturnsSummary() throws Exception {
        when(compareService.compare(eq("octocat"), eq("Hello-World"), any()))
                .thenReturn(new RepositoryCompareResponse(
                        "octocat/Hello-World", "v1.0.0", "main", "ahead",
                        2, 0, 2, "https://github.com/octocat/Hello-World/compare/v1.0.0...main",
                        "gemini-2.5-flash", List.of("App.java"), "Summary", Instant.now()
                ));

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "base": "v1.0.0",
                                  "head": "main"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ahead"))
                .andExpect(jsonPath("$.summary").value("Summary"));
    }

    @Test
    void compareRejectsBlankBase() throws Exception {
        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/compare")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "base": "",
                                  "head": "main"
                                }
                                """))
                .andExpect(status().isBadRequest());
    }
}
