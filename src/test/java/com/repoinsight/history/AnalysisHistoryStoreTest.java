package com.repoinsight.history;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class AnalysisHistoryStoreTest {

    @Autowired
    private AnalysisHistoryStore historyStore;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void cleanTable() {
        jdbcClient.sql("DELETE FROM analysis_history").update();
    }

    @Test
    void recordsQueriesAndDeletesHistoryEntries() {
        historyStore.record("AUDIT", "octocat/Hello-World", "FULL", "gemini-2.5-flash", "Full audit", "Report body");
        historyStore.record("PR_REVIEW", "spring-projects/spring-boot", "PR #1", "gemini-2.5-flash", "Fix", "Review body");

        List<AnalysisHistoryEntry> all = historyStore.findRecent(null, 20);
        assertThat(all).hasSize(2);
        assertThat(all.getFirst().kind()).isEqualTo("PR_REVIEW");

        List<AnalysisHistoryEntry> filtered = historyStore.findRecent("octocat/Hello-World", 20);
        assertThat(filtered).hasSize(1);
        assertThat(filtered.getFirst().output()).isEqualTo("Report body");

        assertThat(historyStore.deleteById(filtered.getFirst().id())).isEqualTo(1);
        assertThat(historyStore.findRecent("octocat/Hello-World", 20)).isEmpty();
    }
}
