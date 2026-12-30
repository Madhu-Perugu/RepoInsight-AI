package com.repoinsight.ingestion;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class CodeChunkerTest {

    private final CodeChunker chunker = new CodeChunker();

    @Test
    void splitsLargeContentIntoOverlappingChunks() {
        String content = IntStream.rangeClosed(1, 100)
                .mapToObj(i -> "line " + i)
                .collect(Collectors.joining("\n"));

        List<String> chunks = chunker.chunk(content, 50, 10);

        assertThat(chunks).hasSize(3);
        assertThat(chunks.get(0)).startsWith("line 1\n").endsWith("line 50");
        assertThat(chunks.get(1)).startsWith("line 41\n").endsWith("line 90");
        assertThat(chunks.get(2)).startsWith("line 81\n").endsWith("line 100");
    }

    @Test
    void returnsEmptyListForBlankContent() {
        assertThat(chunker.chunk("   \n\t  ")).isEmpty();
        assertThat(chunker.chunk(null)).isEmpty();
    }

    @Test
    void splitsJavaFileAtMethodBoundaryWhenLong() {
        StringBuilder sb = new StringBuilder("public class Demo {\n");
        for (int i = 0; i < 40; i++) {
            sb.append("    // padding line ").append(i).append("\n");
        }
        sb.append("    public void secondMethod() {\n");
        for (int i = 0; i < 50; i++) {
            sb.append("        int x").append(i).append(" = ").append(i).append(";\n");
        }
        sb.append("    }\n}\n");

        List<String> chunks = chunker.chunk("src/Demo.java", sb.toString());

        assertThat(chunks).hasSizeGreaterThanOrEqualTo(2);
        assertThat(chunks.get(0)).doesNotContain("public void secondMethod()");
        assertThat(chunks.get(1)).startsWith("    public void secondMethod()");
    }
}
