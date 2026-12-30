package com.repoinsight.history;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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

@WebMvcTest(AnalysisHistoryController.class)
class AnalysisHistoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AnalysisHistoryStore historyStore;

    @Test
    void listHistoryReturnsEntries() throws Exception {
        when(historyStore.findRecent(null, 20)).thenReturn(List.of(
                new AnalysisHistoryEntry(
                        1L, "AUDIT", "octocat/Hello-World", "FULL",
                        "gemini-2.5-flash", "Full audit", "Report", Instant.now()
                )
        ));

        mockMvc.perform(get("/api/v1/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].kind").value("AUDIT"))
                .andExpect(jsonPath("$[0].repository").value("octocat/Hello-World"));
    }

    @Test
    void deleteHistoryReturnsNoContentOrNotFound() throws Exception {
        when(historyStore.deleteById(1L)).thenReturn(1);
        when(historyStore.deleteById(99L)).thenReturn(0);

        mockMvc.perform(delete("/api/v1/history/1")).andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/history/99")).andExpect(status().isNotFound());
    }
}
