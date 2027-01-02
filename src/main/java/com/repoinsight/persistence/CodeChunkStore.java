package com.repoinsight.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * JDBC repository for storing and querying source-code chunks and pgvector embeddings.
 */
@Repository
public class CodeChunkStore {

    private final JdbcClient jdbcClient;

    public CodeChunkStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public void saveChunk(
            long repositoryId,
            String filePath,
            int chunkIndex,
            String content,
            float[] embedding
    ) {
        saveChunk(repositoryId, filePath, chunkIndex, content, embedding, null);
    }

    public void saveChunk(
            long repositoryId,
            String filePath,
            int chunkIndex,
            String content,
            float[] embedding,
            String fileSha
    ) {
        String vectorLiteral = embedding != null ? toVectorLiteral(embedding) : null;
        jdbcClient.sql("""
                INSERT INTO code_chunks (repository_id, file_path, chunk_index, content, file_sha, embedding)
                VALUES (:repositoryId, :filePath, :chunkIndex, :content, :fileSha, CAST(:embedding AS vector))
                ON CONFLICT (repository_id, file_path, chunk_index)
                DO UPDATE SET content = EXCLUDED.content,
                              file_sha = EXCLUDED.file_sha,
                              embedding = EXCLUDED.embedding
                """)
                .param("repositoryId", repositoryId)
                .param("filePath", filePath)
                .param("chunkIndex", chunkIndex)
                .param("content", content)
                .param("fileSha", fileSha)
                .param("embedding", vectorLiteral)
                .update();
    }

    public Map<String, String> findFileShasByRepositoryId(long repositoryId) {
        Map<String, String> shas = new HashMap<>();
        jdbcClient.sql("""
                SELECT DISTINCT file_path, file_sha
                FROM code_chunks
                WHERE repository_id = :repositoryId
                  AND file_sha IS NOT NULL
                """)
                .param("repositoryId", repositoryId)
                .query(rs -> {
                    shas.put(rs.getString("file_path"), rs.getString("file_sha"));
                });
        return shas;
    }

    public int deleteByRepositoryIdAndFilePath(long repositoryId, String filePath) {
        return jdbcClient.sql("""
                DELETE FROM code_chunks
                WHERE repository_id = :repositoryId
                  AND file_path = :filePath
                """)
                .param("repositoryId", repositoryId)
                .param("filePath", filePath)
                .update();
    }

    public List<CodeChunk> findByRepositoryId(long repositoryId) {
        return jdbcClient.sql("""
                SELECT id, repository_id, file_path, chunk_index, content, created_at
                FROM code_chunks
                WHERE repository_id = :repositoryId
                ORDER BY file_path, chunk_index
                """)
                .param("repositoryId", repositoryId)
                .query((rs, rowNum) -> mapRow(rs, null))
                .list();
    }

    public List<CodeChunk> findSimilarChunks(long repositoryId, float[] queryEmbedding, int limit) {
        String queryVector = toVectorLiteral(queryEmbedding);
        return jdbcClient.sql("""
                SELECT id, repository_id, file_path, chunk_index, content, created_at,
                       1 - (embedding <=> CAST(:query AS vector)) AS similarity
                FROM code_chunks
                WHERE repository_id = :repositoryId
                  AND embedding IS NOT NULL
                ORDER BY embedding <=> CAST(:query AS vector)
                LIMIT :limit
                """)
                .param("repositoryId", repositoryId)
                .param("query", queryVector)
                .param("limit", limit)
                .query((rs, rowNum) -> mapRow(rs, rs.getDouble("similarity")))
                .list();
    }

    public int deleteByRepositoryId(long repositoryId) {
        return jdbcClient.sql("DELETE FROM code_chunks WHERE repository_id = :repositoryId")
                .param("repositoryId", repositoryId)
                .update();
    }

    public long countByRepositoryId(long repositoryId) {
        return jdbcClient.sql("SELECT COUNT(*) FROM code_chunks WHERE repository_id = :repositoryId")
                .param("repositoryId", repositoryId)
                .query(Long.class)
                .single();
    }

    static String toVectorLiteral(float[] embedding) {
        if (embedding == null || embedding.length == 0) {
            throw new IllegalArgumentException("Embedding vector must not be null or empty");
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < embedding.length; i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(embedding[i]);
        }
        sb.append(']');
        return sb.toString();
    }

    private CodeChunk mapRow(ResultSet rs, Double similarity) throws SQLException {
        Timestamp createdAt = rs.getTimestamp("created_at");
        return new CodeChunk(
                rs.getLong("id"),
                rs.getLong("repository_id"),
                rs.getString("file_path"),
                rs.getInt("chunk_index"),
                rs.getString("content"),
                similarity,
                createdAt != null ? createdAt.toInstant() : null
        );
    }
}
