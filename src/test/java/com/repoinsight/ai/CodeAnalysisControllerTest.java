package com.repoinsight.ai;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(CodeAnalysisController.class)
class CodeAnalysisControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CodeAnalysisService codeAnalysisService;

    @Test
    void analyzeFileReturnsAnalysisResponse() throws Exception {
        CodeAnalysisResponse response = new CodeAnalysisResponse(
                "octocat/Hello-World",
                "README.md",
                "main",
                "gemini-2.5-flash",
                "Summarize this file",
                "This README introduces the repository."
        );

        when(codeAnalysisService.analyzeFile(eq("octocat"), eq("Hello-World"), any(CodeAnalysisRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "path": "README.md",
                                  "ref": "main",
                                  "question": "Summarize this file"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repository").value("octocat/Hello-World"))
                .andExpect(jsonPath("$.model").value("gemini-2.5-flash"))
                .andExpect(jsonPath("$.analysis").value("This README introduces the repository."));
    }

    @Test
    void analyzeFileRejectsBlankPath() throws Exception {
        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "path": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void analyzeFileMapsAiClientExceptionToBadGateway() throws Exception {
        when(codeAnalysisService.analyzeFile(eq("octocat"), eq("Hello-World"), any(CodeAnalysisRequest.class)))
                .thenThrow(new AiClientException("Failed to reach AI gateway at http://localhost:20128/v1"));

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "path": "README.md"
                                }
                                """))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("AI Gateway Error"))
                .andExpect(jsonPath("$.status").value(502));
    }
}
