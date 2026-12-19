package com.repoinsight.common;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;

@SpringBootTest
class CacheConfigTest {

    @Autowired
    private CacheManager cacheManager;

    @Test
    void registersGitHubCaches() {
        assertThat(cacheManager.getCacheNames()).containsExactlyInAnyOrder(
                CacheConfig.GITHUB_REPOS_CACHE,
                CacheConfig.GITHUB_TREES_CACHE,
                CacheConfig.GITHUB_FILES_CACHE
        );
    }
}
