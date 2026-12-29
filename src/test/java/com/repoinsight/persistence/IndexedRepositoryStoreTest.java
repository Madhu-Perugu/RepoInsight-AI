package com.repoinsight.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;

@SpringBootTest
class IndexedRepositoryStoreTest {

    @Autowired
    private IndexedRepositoryStore store;

    @Autowired
    private JdbcClient jdbcClient;

    @BeforeEach
    void cleanTable() {
        jdbcClient.sql("DELETE FROM repositories").update();
    }

    @Test
    void upsertInsertsAndUpdatesRepository() {
        IndexedRepository initial = new IndexedRepository(
                null,
                "octocat",
                "Hello-World",
                "octocat/Hello-World",
                "First repo",
                "main",
                "Java",
                10,
                2,
                "https://github.com/octocat/Hello-World",
                Instant.now()
        );

        IndexedRepository saved = store.upsert(initial);
        assertThat(saved.id()).isNotNull();
        assertThat(saved.stars()).isEqualTo(10);

        IndexedRepository updated = new IndexedRepository(
                null,
                "octocat",
                "Hello-World",
                "octocat/Hello-World",
                "Updated description",
                "main",
                "Java",
                99,
                5,
                "https://github.com/octocat/Hello-World",
                Instant.now()
        );

        IndexedRepository reSaved = store.upsert(updated);
        assertThat(reSaved.id()).isEqualTo(saved.id());
        assertThat(reSaved.description()).isEqualTo("Updated description");
        assertThat(reSaved.stars()).isEqualTo(99);
    }

    @Test
    void findAllAndDeleteByFullName() {
        store.upsert(new IndexedRepository(
                null, "spring-projects", "spring-boot", "spring-projects/spring-boot",
                "Spring Boot", "main", "Java", 75000, 40000,
                "https://github.com/spring-projects/spring-boot", Instant.now()
        ));

        List<IndexedRepository> all = store.findAll();
        assertThat(all).hasSize(1);
        assertThat(store.deleteByFullName("spring-projects/spring-boot")).isEqualTo(1);
        assertThat(store.findByFullName("spring-projects/spring-boot")).isEmpty();
    }

    @Test
    void supportsMultipleBranchesForSameRepository() {
        store.upsert(new IndexedRepository(
                null, "octocat", "Hello-World", "octocat/Hello-World",
                "Main branch", "main", "Java", 10, 2,
                "https://github.com/octocat/Hello-World", Instant.now()
        ));
        store.upsert(new IndexedRepository(
                null, "octocat", "Hello-World", "octocat/Hello-World",
                "Develop branch", "develop", "Java", 10, 2,
                "https://github.com/octocat/Hello-World", Instant.now().plusSeconds(5)
        ));

        assertThat(store.findAll()).hasSize(2);
        assertThat(store.findByFullNameAndBranch("octocat/Hello-World", "main"))
                .get().extracting(IndexedRepository::description).isEqualTo("Main branch");
        assertThat(store.findByFullNameAndBranch("octocat/Hello-World", "develop"))
                .get().extracting(IndexedRepository::description).isEqualTo("Develop branch");

        assertThat(store.deleteByFullNameAndBranch("octocat/Hello-World", "main")).isEqualTo(1);
        assertThat(store.findAll()).hasSize(1);
    }
}
