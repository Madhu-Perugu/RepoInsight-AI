package com.repoinsight;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point for the RepoInsight AI Spring Boot application.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RepoInsightApplication {

    public static void main(String[] args) {
        SpringApplication.run(RepoInsightApplication.class, args);
    }
}
