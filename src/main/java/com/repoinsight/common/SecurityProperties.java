package com.repoinsight.common;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Security and CORS configuration properties under {@code app.security.*}.
 */
@ConfigurationProperties(prefix = "app.security")
public record SecurityProperties(
        String apiKey,
        List<String> allowedOrigins
) {
}
