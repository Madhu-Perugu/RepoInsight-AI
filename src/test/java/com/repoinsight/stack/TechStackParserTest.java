package com.repoinsight.stack;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.json.JsonMapper;

class TechStackParserTest {

    private final TechStackParser parser = new TechStackParser(JsonMapper.builder().build());

    @Test
    void parsesMavenPomDependencies() {
        String pom = """
                <project>
                  <dependencies>
                    <dependency>
                      <groupId>org.springframework.boot</groupId>
                      <artifactId>spring-boot-starter-webmvc</artifactId>
                    </dependency>
                    <dependency>
                      <groupId>com.h2database</groupId>
                      <artifactId>h2</artifactId>
                      <version>2.3.232</version>
                      <scope>test</scope>
                    </dependency>
                  </dependencies>
                </project>
                """;

        List<DependencyInfo> deps = parser.parse("pom.xml", pom);

        assertThat(deps).hasSize(2);
        assertThat(deps.get(0)).isEqualTo(
                new DependencyInfo("Maven", "org.springframework.boot:spring-boot-starter-webmvc", "managed", "compile")
        );
        assertThat(deps.get(1)).isEqualTo(
                new DependencyInfo("Maven", "com.h2database:h2", "2.3.232", "test")
        );
    }

    @Test
    void parsesPackageJsonDependencies() {
        String pkg = """
                {
                  "dependencies": { "react": "^19.0.0" },
                  "devDependencies": { "vitest": "^3.0.7" }
                }
                """;

        List<DependencyInfo> deps = parser.parse("frontend/package.json", pkg);

        assertThat(deps).containsExactlyInAnyOrder(
                new DependencyInfo("npm", "react", "^19.0.0", "runtime"),
                new DependencyInfo("npm", "vitest", "^3.0.7", "dev")
        );
    }

    @Test
    void parsesRequirementsTxtAndGoMod() {
        List<DependencyInfo> pyDeps = parser.parse("requirements.txt", "# comment\nfastapi==0.115.0\npytest>=8.0\n");
        assertThat(pyDeps).containsExactly(
                new DependencyInfo("PyPI", "fastapi", "==0.115.0", "runtime"),
                new DependencyInfo("PyPI", "pytest", ">=8.0", "runtime")
        );

        List<DependencyInfo> goDeps = parser.parse("go.mod", "module example.com/app\n\nrequire (\n\tgithub.com/gin-gonic/gin v1.10.0\n)\n");
        assertThat(goDeps).containsExactly(
                new DependencyInfo("Go", "github.com/gin-gonic/gin", "v1.10.0", "runtime")
        );
    }
}
