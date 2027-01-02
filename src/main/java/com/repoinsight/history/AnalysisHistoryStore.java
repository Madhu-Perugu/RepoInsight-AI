package com.repoinsight.history;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * JDBC repository for persisting and querying AI analysis history in PostgreSQL.
 */
@Repository
public class AnalysisHistoryStore {

    private final JdbcClient jdbcClient;

    public AnalysisHistoryStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void record(
            String kind,
            String repository,
            String target,
            String model,
            String promptSummary,
            String output
    ) {
        jdbcClient.sql("""
                INSERT INTO analysis_history (
                    kind, repository, target, model, prompt_summary, output, created_at
                ) VALUES (
                    :kind, :repository, :target, :model, :promptSummary, :output, :createdAt
                )
                """)
                .param("kind", kind)
                .param("repository", repository)
                .param("target", target)
                .param("model", model)
                .param("promptSummary", promptSummary)
                .param("output", output)
                .param("createdAt", Timestamp.from(Instant.now()))
                .update();
    }

    public List<AnalysisHistoryEntry> findRecent(String repository, int limit) {
        int clampedLimit = limit <= 0 ? 20 : Math.min(limit, 100);
        if (repository != null && !repository.isBlank()) {
            return jdbcClient.sql("""
                    SELECT id, kind, repository, target, model, prompt_summary, output, created_at
                    FROM analysis_history
                    WHERE repository = :repository
                    ORDER BY created_at DESC, id DESC
                    LIMIT :limit
                    """)
                    .param("repository", repository.trim())
                    .param("limit", clampedLimit)
                    .query(this::mapRow)
                    .list();
        }
        return jdbcClient.sql("""
                SELECT id, kind, repository, target, model, prompt_summary, output, created_at
                FROM analysis_history
                ORDER BY created_at DESC, id DESC
                LIMIT :limit
                """)
                .param("limit", clampedLimit)
                .query(this::mapRow)
                .list();
    }

    public int deleteById(long id) {
        return jdbcClient.sql("DELETE FROM analysis_history WHERE id = :id")
                .param("id", id)
                .update();
    }

    public int deleteOlderThan(Instant cutoff) {
        return jdbcClient.sql("DELETE FROM analysis_history WHERE created_at < :cutoff")
                .param("cutoff", Timestamp.from(cutoff))
                .update();
    }

    private AnalysisHistoryEntry mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp ts = rs.getTimestamp("created_at");
        return new AnalysisHistoryEntry(
                rs.getLong("id"),
                rs.getString("kind"),
                rs.getString("repository"),
                rs.getString("target"),
                rs.getString("model"),
                rs.getString("prompt_summary"),
                rs.getString("output"),
                ts != null ? ts.toInstant() : null
        );
    }
}
