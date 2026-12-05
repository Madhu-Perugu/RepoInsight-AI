package com.repoinsight.ingestion;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Splits source files into overlapping line-based chunks for embedding and retrieval.
 */
@Component
public class CodeChunker {

    static final int DEFAULT_MAX_LINES = 80;
    static final int DEFAULT_OVERLAP_LINES = 10;

    public List<String> chunk(String content) {
        return chunk(content, DEFAULT_MAX_LINES, DEFAULT_OVERLAP_LINES);
    }

    public List<String> chunk(String content, int maxLines, int overlapLines) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        if (maxLines <= 0) {
            throw new IllegalArgumentException("maxLines must be positive");
        }
        if (overlapLines < 0 || overlapLines >= maxLines) {
            throw new IllegalArgumentException("overlapLines must be >= 0 and < maxLines");
        }

        List<String> lines = content.lines().toList();
        if (lines.isEmpty()) {
            return List.of();
        }

        List<String> chunks = new ArrayList<>();
        int step = maxLines - overlapLines;
        for (int start = 0; start < lines.size(); start += step) {
            int end = Math.min(start + maxLines, lines.size());
            String chunkText = String.join("\n", lines.subList(start, end));
            if (!chunkText.isBlank()) {
                chunks.add(chunkText);
            }
            if (end == lines.size()) {
                break;
            }
        }
        return chunks;
    }
}
