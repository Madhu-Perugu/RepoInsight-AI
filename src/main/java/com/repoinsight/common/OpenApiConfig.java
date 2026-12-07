package com.repoinsight.common;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures OpenAPI 3 metadata for Swagger UI and {@code /v3/api-docs}.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI repoInsightOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("RepoInsight AI API")
                        .version("0.1.0")
                        .description("AI-powered GitHub repository intelligence platform: "
                                + "ingestion, pgvector semantic search, RAG Q&A, audits, and PR reviews.")
                        .license(new License()
                                .name("MIT License")
                                .url("https://opensource.org/licenses/MIT")));
    }
}
