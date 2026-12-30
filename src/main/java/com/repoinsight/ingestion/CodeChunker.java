package com.repoinsight.ingestion;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/**
 * Splits source files into chunks, preferring language declaration boundaries
 * (classes, methods, functions) when available and falling back to overlapping line windows.
 */
@Component
public class CodeChunker {

    static final int DEFAULT_MAX_LINES = 80;
    static final int DEFAULT_OVERLAP_LINES = 10;
    static final int MIN_BOUNDARY_LINES = 20;

    private static final Set<String> BOUNDARY_EXTENSIONS = Set.of(
            ".java", ".kt", ".kts", ".py", ".js", ".jsx", ".ts", ".tsx", ".go", ".cs"
    );

    private static final Pattern DECLARATION_PATTERN = Pattern.compile(
            "^\\s*(?:"
                    + "(?:public|protected|private|static|final|abstract|async|export|default)\\s+)*"
                    + "(?:class|interface|record|enum|def|function|func)\\b"
                    + "|^\\s*(?:public|protected|private)\\s+[\\w<>\\[\\], ?]+\\s+\\w+\\s*\\("
    );

    public List<String> chunk(String content) {
        return chunk(content, DEFAULT_MAX_LINES, DEFAULT_OVERLAP_LINES);
    }

    public List<String> chunk(String filePath, String content) {
        if (content == null || content.isBlank()) {
            return List.of();
        }
        if (!supportsBoundaryChunking(filePath)) {
            return chunk(content);
        }

        List<String> lines = content.lines().toList();
        if (lines.size() <= DEFAULT_MAX_LINES) {
            return List.of(String.join("\n", lines));
        }

        List<String> chunks = new ArrayList<>();
        int start = 0;
        while (start < lines.size()) {
            int maxEnd = Math.min(start + DEFAULT_MAX_LINES, lines.size());
            if (maxEnd == lines.size()) {
                addIfNotBlank(chunks, lines.subList(start, maxEnd));
                break;
            }

            int splitEnd = findLastBoundary(lines, start + MIN_BOUNDARY_LINES, maxEnd);
            if (splitEnd > start) {
                addIfNotBlank(chunks, lines.subList(start, splitEnd));
                start = splitEnd;
            } else {
                addIfNotBlank(chunks, lines.subList(start, maxEnd));
                start = maxEnd - DEFAULT_OVERLAP_LINES;
            }
        }
        return chunks;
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
            addIfNotBlank(chunks, lines.subList(start, end));
            if (end == lines.size()) {
                break;
            }
        }
        return chunks;
    }

    private static boolean supportsBoundaryChunking(String filePath) {
        if (filePath == null) {
            return false;
        }
        int dot = filePath.lastIndexOf('.');
        return dot >= 0 && BOUNDARY_EXTENSIONS.contains(filePath.substring(dot).toLowerCase());
    }

    private static int findLastBoundary(List<String> lines, int fromIndex, int toExclusive) {
        for (int i = toExclusive - 1; i >= fromIndex; i--) {
            if (DECLARATION_PATTERN.matcher(lines.get(i)).find()) {
                return i;
            }
        }
        return -1;
    }

    private static void addIfNotBlank(List<String> chunks, List<String> slice) {
        String text = String.join("\n", slice);
        if (!text.isBlank()) {
            chunks.add(text);
        }
    }
}
