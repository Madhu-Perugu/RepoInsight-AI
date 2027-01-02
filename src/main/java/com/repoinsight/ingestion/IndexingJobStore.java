package com.repoinsight.ingestion;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * JDBC repository for persisting asynchronous repository indexing job history in PostgreSQL.
 */
@Repository
public class IndexingJobStore {

    private final JdbcClient jdbcClient;

    public IndexingJobStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public IndexingJob save(IndexingJob job) {
        jdbcClient.sql("""
                INSERT INTO indexing_jobs (
                    job_id, repository, branch, status,
                    files_processed, chunks_stored, embeddings_generated,
                    error_message, created_at, updated_at, completed_at
                ) VALUES (
                    :jobId, :repository, :branch, :status,
                    :filesProcessed, :chunksStored, :embeddingsGenerated,
                    :errorMessage, :createdAt, :updatedAt, :completedAt
                )
                """)
                .param("jobId", job.jobId())
                .param("repository", job.repository())
                .param("branch", job.branch())
                .param("status", job.status().name())
                .param("filesProcessed", job.result() != null ? job.result().filesProcessed() : null)
                .param("chunksStored", job.result() != null ? job.result().chunksStored() : null)
                .param("embeddingsGenerated", job.result() != null ? job.result().embeddingsGenerated() : null)
                .param("errorMessage", job.errorMessage())
                .param("createdAt", Timestamp.from(job.createdAt()))
                .param("updatedAt", Timestamp.from(job.updatedAt()))
                .param("completedAt", job.completedAt() != null ? Timestamp.from(job.completedAt()) : null)
                .update();
        return job;
    }

    public Optional<IndexingJob> findById(String jobId) {
        return jdbcClient.sql("""
                SELECT job_id, repository, branch, status,
                       files_processed, chunks_stored, embeddings_generated,
                       error_message, created_at, updated_at, completed_at
                FROM indexing_jobs
                WHERE job_id = :jobId
                """)
                .param("jobId", jobId)
                .query(this::mapRow)
                .optional();
    }

    public List<IndexingJob> findAll() {
        return jdbcClient.sql("""
                SELECT job_id, repository, branch, status,
                       files_processed, chunks_stored, embeddings_generated,
                       error_message, created_at, updated_at, completed_at
                FROM indexing_jobs
                ORDER BY created_at DESC
                """)
                .query(this::mapRow)
                .list();
    }

    public IndexingJob markRunning(String jobId) {
        jdbcClient.sql("""
                UPDATE indexing_jobs
                SET status = :status,
                    updated_at = :updatedAt
                WHERE job_id = :jobId
                """)
                .param("status", IndexingJobStatus.RUNNING.name())
                .param("updatedAt", Timestamp.from(Instant.now()))
                .param("jobId", jobId)
                .update();
        return findById(jobId).orElse(null);
    }

    public IndexingJob markCompleted(String jobId, IndexingResult result) {
        Instant now = Instant.now();
        jdbcClient.sql("""
                UPDATE indexing_jobs
                SET status = :status,
                    branch = :branch,
                    files_processed = :filesProcessed,
                    chunks_stored = :chunksStored,
                    embeddings_generated = :embeddingsGenerated,
                    error_message = NULL,
                    updated_at = :updatedAt,
                    completed_at = :completedAt
                WHERE job_id = :jobId
                """)
                .param("status", IndexingJobStatus.COMPLETED.name())
                .param("branch", result.branch())
                .param("filesProcessed", result.filesProcessed())
                .param("chunksStored", result.chunksStored())
                .param("embeddingsGenerated", result.embeddingsGenerated())
                .param("updatedAt", Timestamp.from(now))
                .param("completedAt", Timestamp.from(now))
                .param("jobId", jobId)
                .update();
        return findById(jobId).orElse(null);
    }

    public IndexingJob markFailed(String jobId, String errorMessage) {
        Instant now = Instant.now();
        jdbcClient.sql("""
                UPDATE indexing_jobs
                SET status = :status,
                    error_message = :errorMessage,
                    updated_at = :updatedAt,
                    completed_at = :completedAt
                WHERE job_id = :jobId
                """)
                .param("status", IndexingJobStatus.FAILED.name())
                .param("errorMessage", errorMessage)
                .param("updatedAt", Timestamp.from(now))
                .param("completedAt", Timestamp.from(now))
                .param("jobId", jobId)
                .update();
        return findById(jobId).orElse(null);
    }

    public int deleteOlderThan(Instant cutoff) {
        return jdbcClient.sql("""
                DELETE FROM indexing_jobs
                WHERE created_at < :cutoff
                  AND status IN ('COMPLETED', 'FAILED')
                """)
                .param("cutoff", Timestamp.from(cutoff))
                .update();
    }

    private IndexingJob mapRow(ResultSet rs, int rowNum) throws SQLException {
        String repository = rs.getString("repository");
        String branch = rs.getString("branch");
        Timestamp createdAtTs = rs.getTimestamp("created_at");
        Timestamp updatedAtTs = rs.getTimestamp("updated_at");
        Timestamp completedAtTs = rs.getTimestamp("completed_at");

        Integer filesProcessed = rs.getObject("files_processed", Integer.class);
        Integer chunksStored = rs.getObject("chunks_stored", Integer.class);
        Boolean embeddingsGenerated = rs.getObject("embeddings_generated", Boolean.class);

        IndexingResult result = (filesProcessed != null && chunksStored != null && embeddingsGenerated != null)
                ? new IndexingResult(
                        repository,
                        branch,
                        filesProcessed,
                        chunksStored,
                        embeddingsGenerated,
                        completedAtTs != null ? completedAtTs.toInstant() : null
                )
                : null;

        return new IndexingJob(
                rs.getString("job_id"),
                repository,
                branch,
                IndexingJobStatus.valueOf(rs.getString("status")),
                result,
                rs.getString("error_message"),
                createdAtTs != null ? createdAtTs.toInstant() : null,
                updatedAtTs != null ? updatedAtTs.toInstant() : null,
                completedAtTs != null ? completedAtTs.toInstant() : null
        );
    }
}
