package com.repoinsight.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * JDBC repository for managing {@link IndexedRepository} metadata in PostgreSQL.
 */
@Repository
public class IndexedRepositoryStore {

    private final JdbcClient jdbcClient;

    public IndexedRepositoryStore(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    public IndexedRepository upsert(IndexedRepository repository) {
        Instant now = repository.indexedAt() != null ? repository.indexedAt() : Instant.now();
        Optional<IndexedRepository> existing = findByFullName(repository.fullName());

        if (existing.isPresent()) {
            jdbcClient.sql("""
                    UPDATE repositories
                    SET owner = :owner,
                        name = :name,
                        description = :description,
                        default_branch = :defaultBranch,
                        language = :language,
                        stars = :stars,
                        forks = :forks,
                        url = :url,
                        indexed_at = :indexedAt
                    WHERE full_name = :fullName
                    """)
                    .param("owner", repository.owner())
                    .param("name", repository.name())
                    .param("description", repository.description())
                    .param("defaultBranch", repository.defaultBranch())
                    .param("language", repository.language())
                    .param("stars", repository.stars())
                    .param("forks", repository.forks())
                    .param("url", repository.url())
                    .param("indexedAt", Timestamp.from(now))
                    .param("fullName", repository.fullName())
                    .update();
        } else {
            jdbcClient.sql("""
                    INSERT INTO repositories (
                        owner, name, full_name, description, default_branch,
                        language, stars, forks, url, indexed_at
                    ) VALUES (
                        :owner, :name, :fullName, :description, :defaultBranch,
                        :language, :stars, :forks, :url, :indexedAt
                    )
                    """)
                    .param("owner", repository.owner())
                    .param("name", repository.name())
                    .param("fullName", repository.fullName())
                    .param("description", repository.description())
                    .param("defaultBranch", repository.defaultBranch())
                    .param("language", repository.language())
                    .param("stars", repository.stars())
                    .param("forks", repository.forks())
                    .param("url", repository.url())
                    .param("indexedAt", Timestamp.from(now))
                    .update();
        }

        return findByFullName(repository.fullName()).orElseThrow();
    }

    public Optional<IndexedRepository> findByFullName(String fullName) {
        return jdbcClient.sql("""
                SELECT id, owner, name, full_name, description, default_branch,
                       language, stars, forks, url, indexed_at
                FROM repositories
                WHERE full_name = :fullName
                """)
                .param("fullName", fullName)
                .query(this::mapRow)
                .optional();
    }

    public List<IndexedRepository> findAll() {
        return jdbcClient.sql("""
                SELECT id, owner, name, full_name, description, default_branch,
                       language, stars, forks, url, indexed_at
                FROM repositories
                ORDER BY indexed_at DESC
                """)
                .query(this::mapRow)
                .list();
    }

    public int deleteByFullName(String fullName) {
        return jdbcClient.sql("DELETE FROM repositories WHERE full_name = :fullName")
                .param("fullName", fullName)
                .update();
    }

    private IndexedRepository mapRow(ResultSet rs, int rowNum) throws SQLException {
        Timestamp indexedAt = rs.getTimestamp("indexed_at");
        return new IndexedRepository(
                rs.getLong("id"),
                rs.getString("owner"),
                rs.getString("name"),
                rs.getString("full_name"),
                rs.getString("description"),
                rs.getString("default_branch"),
                rs.getString("language"),
                rs.getInt("stars"),
                rs.getInt("forks"),
                rs.getString("url"),
                indexedAt != null ? indexedAt.toInstant() : null
        );
    }
}
