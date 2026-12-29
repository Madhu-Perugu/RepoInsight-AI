package com.repoinsight.rag;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@WebMvcTest(RepositoryQaController.class)
class RepositoryQaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RepositoryQaService qaService;

    @Test
    void askReturnsGroundedAnswerAndReferences() throws Exception {
        RepositoryQuestionResponse response = new RepositoryQuestionResponse(
                "octocat/Hello-World",
                "How does it work?",
                "gemini-2.5-flash",
                "It prints Hello World.",
                List.of(new CodeReference("README", 0, 0.95, "Hello World!"))
        );

        when(qaService.ask(eq("octocat"), eq("Hello-World"), any(RepositoryQuestionRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question": "How does it work?",
                                  "topK": 5
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.answer").value("It prints Hello World."))
                .andExpect(jsonPath("$.references[0].filePath").value("README"));
    }

    @Test
    void askRejectsBlankQuestion() throws Exception {
        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question": ""
                                }
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void askReturnsNotFoundWhenRepositoryNotIndexed() throws Exception {
        when(qaService.ask(eq("unknown"), eq("repo"), any(RepositoryQuestionRequest.class)))
                .thenThrow(new RepositoryNotIndexedException("unknown/repo"));

        mockMvc.perform(post("/api/v1/repositories/unknown/repo/ask")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question": "Explain this"
                                }
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Repository Not Indexed"))
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void searchReturnsMatchingCodeReferences() throws Exception {
        when(qaService.search("octocat", "Hello-World", "hello", 5, null))
                .thenReturn(List.of(new CodeReference("README", 0, 0.89, "Hello World!")));

        mockMvc.perform(get("/api/v1/repositories/octocat/Hello-World/search")
                        .param("query", "hello")
                        .param("topK", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].filePath").value("README"))
                .andExpect(jsonPath("$[0].similarity").value(0.89));
    }

    @Test
    void askStreamReturnsSseStream() throws Exception {
        SseEmitter emitter = new SseEmitter();
        emitter.send(SseEmitter.event().name("token").data("Hello"));
        emitter.complete();

        when(qaService.askStream(eq("octocat"), eq("Hello-World"), any(RepositoryQuestionRequest.class)))
                .thenReturn(emitter);

        mockMvc.perform(post("/api/v1/repositories/octocat/Hello-World/ask/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "question": "Stream test"
                                }
                                """))
                .andExpect(status().isOk());
    }
}
