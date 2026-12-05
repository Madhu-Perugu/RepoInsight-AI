package com.repoinsight.ai;

import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Client for sending chat completion requests to OmniRoute (or any OpenAI-compatible Gemini endpoint).
 */
@Component
public class OmniRouteClient {

    private final RestClient restClient;
    private final AiProperties properties;

    public OmniRouteClient(RestClient.Builder builder, AiProperties properties) {
        this.properties = properties;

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
}
