package com.repoinsight.ai;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Client for sending chat completion requests to OmniRoute (or any OpenAI-compatible Gemini endpoint).
 */
@Component
public class OmniRouteClient {

    private final RestClient restClient;
    private final AiProperties properties;
    private final JsonMapper jsonMapper;

    public OmniRouteClient(RestClient.Builder builder, AiProperties properties, JsonMapper jsonMapper) {
        this.properties = properties;
        this.jsonMapper = jsonMapper;

        RestClient.Builder configured = builder
                .baseUrl(properties.baseUrl())
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultStatusHandler(HttpStatusCode::isError, (request, response) -> {
                    throw new AiClientException(
                            "AI gateway returned status " + response.getStatusCode()
                                    + " for " + request.getURI().getPath()
                    );
                });

        if (properties.apiKey() != null && !properties.apiKey().isBlank()) {
            configured.defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey().trim());
        }

        this.restClient = configured.build();
    }

    public String chat(String systemPrompt, String userPrompt) {
        ChatCompletionRequest request = new ChatCompletionRequest(
                properties.model(),
                List.of(
                        new ChatCompletionRequest.Message("system", systemPrompt),
                        new ChatCompletionRequest.Message("user", userPrompt)
                )
        );

        try {
            ChatCompletionResponse response = restClient.post()
                    .uri("/chat/completions")
                    .body(request)
                    .retrieve()
                    .body(ChatCompletionResponse.class);

            if (response == null || response.choices() == null || response.choices().isEmpty()
                    || response.choices().getFirst().message() == null) {
                throw new AiClientException("AI gateway returned an empty completion response");
            }

            return response.choices().getFirst().message().content();
        } catch (AiClientException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AiClientException("Failed to reach AI gateway at " + properties.baseUrl(), ex);
        }
    }

    public float[] embed(String text) {
        EmbeddingRequest request = new EmbeddingRequest(properties.embeddingModel(), text);

        try {
            EmbeddingResponse response = restClient.post()
                    .uri("/embeddings")
                    .body(request)
                    .retrieve()
                    .body(EmbeddingResponse.class);

            if (response == null || response.data() == null || response.data().isEmpty()
                    || response.data().getFirst().embedding() == null) {
                throw new AiClientException("AI gateway returned an empty embedding response");
            }

            return response.data().getFirst().embedding();
        } catch (AiClientException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AiClientException("Failed to reach AI gateway at " + properties.baseUrl(), ex);
        }
    }

    public String getConfiguredModel() {
        return properties.model();
    }

    public void streamChat(String systemPrompt, String userPrompt, Consumer<String> onToken) {
        Map<String, Object> request = Map.of(
                "model", properties.model(),
                "stream", true,
                "messages", List.of(
                        Map.of("role", "system", "content", systemPrompt),
                        Map.of("role", "user", "content", userPrompt)
                )
        );

        try {
            restClient.post()
                    .uri("/chat/completions")
                    .accept(MediaType.TEXT_EVENT_STREAM, MediaType.APPLICATION_JSON)
                    .body(request)
                    .exchange((req, res) -> {
                        if (res.getStatusCode().isError()) {
                            throw new AiClientException(
                                    "AI gateway returned status " + res.getStatusCode()
                                            + " for " + req.getURI().getPath()
                            );
                        }
                        try (BufferedReader reader = new BufferedReader(
                                new InputStreamReader(res.getBody(), StandardCharsets.UTF_8))) {
                            String line;
                            while ((line = reader.readLine()) != null) {
                                if (!line.startsWith("data:")) {
                                    continue;
                                }
                                String data = line.substring(5).trim();
                                if (data.isEmpty() || "[DONE]".equals(data)) {
                                    continue;
                                }
                                JsonNode root = jsonMapper.readTree(data);
                                String delta = root.path("choices").path(0)
                                        .path("delta").path("content").asString("");
                                if (!delta.isEmpty()) {
                                    onToken.accept(delta);
                                }
                            }
                        } catch (IOException ex) {
                            throw new AiClientException("Error reading streaming AI response", ex);
                        }
                        return null;
                    });
        } catch (AiClientException ex) {
            throw ex;
        } catch (RestClientException ex) {
            throw new AiClientException("Failed to reach AI gateway at " + properties.baseUrl(), ex);
        }
    }
}
