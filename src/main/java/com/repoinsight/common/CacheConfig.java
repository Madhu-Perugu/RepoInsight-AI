package com.repoinsight.common;

import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cache.caffeine.CaffeineCacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configures bounded in-memory Caffeine caches for GitHub API responses.
 */
@Configuration
@EnableCaching
public class CacheConfig {

    public static final String GITHUB_REPOS_CACHE = "github-repos";
    public static final String GITHUB_TREES_CACHE = "github-trees";
    public static final String GITHUB_FILES_CACHE = "github-files";

    @Bean
    public CacheManager cacheManager() {
        CaffeineCacheManager manager = new CaffeineCacheManager(
                GITHUB_REPOS_CACHE,
                GITHUB_TREES_CACHE,
                GITHUB_FILES_CACHE
        );
        manager.setCaffeine(Caffeine.newBuilder()
                .expireAfterWrite(Duration.ofMinutes(5))
                .maximumSize(500));
        return manager;
    }
}
