package com.repoinsight.stack;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(TechStackController.class)
class TechStackControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TechStackService techStackService;

    @Test
    void getTechStackReturnsReport() throws Exception {
        when(techStackService.analyzeStack("octocat", "Hello-World", null))
                .thenReturn(new TechStackReport(
                        "octocat/Hello-World",
                        "main",
                        "Java",
                        List.of("Java / Maven", "Node.js / npm"),
                        List.of("pom.xml", "frontend/package.json"),
                        1,
                        List.of(new DependencyInfo("npm", "react", "^19.0.0", "runtime"))
                ));

        mockMvc.perform(get("/api/v1/repositories/octocat/Hello-World/stack"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ecosystems[0]").value("Java / Maven"))
                .andExpect(jsonPath("$.dependencyCount").value(1))
                .andExpect(jsonPath("$.dependencies[0].name").value("react"));
    }
}
