package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class SourceFileFilterTest {

    private final SourceFileFilter filter = new SourceFileFilter();

    @Test
    void acceptsSourceAndConfigFiles() {
        assertThat(filter.isIndexable("src/main/java/com/repoinsight/App.java")).isTrue();
        assertThat(filter.isIndexable("pom.xml")).isTrue();
        assertThat(filter.isIndexable("README.md")).isTrue();
        assertThat(filter.isIndexable("Dockerfile")).isTrue();
    }

    @Test
    void rejectsBinariesLockfilesAndBuildDirs() {
        assertThat(filter.isIndexable("target/classes/App.class")).isFalse();
        assertThat(filter.isIndexable("frontend/node_modules/react/index.js")).isFalse();
        assertThat(filter.isIndexable("package-lock.json")).isFalse();
        assertThat(filter.isIndexable("assets/logo.png")).isFalse();
        assertThat(filter.isIndexable("")).isFalse();
    }
}
