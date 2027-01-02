package com.repoinsight.common;

import com.repoinsight.webhook.WebhookProperties;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configures Cross-Origin Resource Sharing (CORS) for frontend clients.
 */
@Configuration
@EnableConfigurationProperties({
        SecurityProperties.class,
        WebhookProperties.class,
        RateLimitProperties.class,
        RetentionProperties.class
})
public class WebConfig implements WebMvcConfigurer {

    private final SecurityProperties securityProperties;

    public WebConfig(SecurityProperties securityProperties) {
        this.securityProperties = securityProperties;
    }

    @Override
    public void addCorsMappings(CorsRegistry registry) {
        List<String> origins = securityProperties.allowedOrigins();
        String[] allowed = (origins != null && !origins.isEmpty())
                ? origins.toArray(String[]::new)
                : new String[] {"http://localhost:3000", "http://localhost:5173"};

        registry.addMapping("/api/**")
                .allowedOrigins(allowed)
                .allowedMethods("GET", "POST", "PUT", "DELETE", "OPTIONS")
                .allowedHeaders("Content-Type", "Authorization", "X-API-Key")
                .maxAge(3600);
    }
}
