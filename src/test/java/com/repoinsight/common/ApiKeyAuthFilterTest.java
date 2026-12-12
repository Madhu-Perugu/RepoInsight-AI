package com.repoinsight.common;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
        "app.security.api-key=secret-token",
        "app.security.allowed-origins=http://localhost:5173"
})
@AutoConfigureMockMvc
class ApiKeyAuthFilterTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthEndpointBypassesApiKey() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpointRejectsMissingApiKey() throws Exception {
        mockMvc.perform(get("/api/v1/repositories"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.title").value("Unauthorized"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void protectedEndpointAllowsValidXApiKeyHeader() throws Exception {
        mockMvc.perform(get("/api/v1/repositories")
                        .header("X-API-Key", "secret-token"))
                .andExpect(status().isOk());
    }

    @Test
    void protectedEndpointAllowsValidBearerToken() throws Exception {
        mockMvc.perform(get("/api/v1/repositories")
                        .header("Authorization", "Bearer secret-token"))
                .andExpect(status().isOk());
    }

    @Test
    void corsPreflightAllowsConfiguredOriginWithoutApiKey() throws Exception {
        mockMvc.perform(options("/api/v1/repositories")
                        .header("Origin", "http://localhost:5173")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
