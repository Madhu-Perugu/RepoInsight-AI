package com.repoinsight.stack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Parses common dependency manifest files ({@code pom.xml}, {@code package.json},
 * {@code requirements.txt}, {@code go.mod}) into {@link DependencyInfo} entries.
 */
@Component
public class TechStackParser {

    private static final Pattern MAVEN_DEP_PATTERN = Pattern.compile(
            "<dependency>\\s*(.*?)</dependency>", Pattern.DOTALL);
    private static final Pattern MAVEN_GROUP_PATTERN = Pattern.compile("<groupId>([^<]+)</groupId>");
    private static final Pattern MAVEN_ARTIFACT_PATTERN = Pattern.compile("<artifactId>([^<]+)</artifactId>");
    private static final Pattern MAVEN_VERSION_PATTERN = Pattern.compile("<version>([^<]+)</version>");
    private static final Pattern MAVEN_SCOPE_PATTERN = Pattern.compile("<scope>([^<]+)</scope>");

    private static final Pattern PYTHON_REQ_PATTERN = Pattern.compile(
            "^([A-Za-z0-9_.-]+)(?:\\s*([=<>!~]+)\\s*([^\\s#;]+))?");
    private static final Pattern GO_REQ_PATTERN = Pattern.compile(
            "^(?:require\\s+)?([a-zA-Z0-9._-]+/[a-zA-Z0-9._/-]+)\\s+(v[^\\s]+)");

    private final JsonMapper jsonMapper;

    public TechStackParser(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public List<DependencyInfo> parse(String path, String content) {
        if (path == null || content == null || content.isBlank()) {
            return List.of();
        }
        String fileName = path.contains("/") ? path.substring(path.lastIndexOf('/') + 1) : path;
        return switch (fileName) {
            case "pom.xml" -> parseMavenPom(content);
            case "package.json" -> parsePackageJson(content);
            case "requirements.txt" -> parseRequirementsTxt(content);
            case "go.mod" -> parseGoMod(content);
            default -> List.of();
        };
    }

    private List<DependencyInfo> parseMavenPom(String content) {
        List<DependencyInfo> deps = new ArrayList<>();
        Matcher matcher = MAVEN_DEP_PATTERN.matcher(content);
        while (matcher.find()) {
            String block = matcher.group(1);
            String groupId = extractFirst(MAVEN_GROUP_PATTERN, block);
            String artifactId = extractFirst(MAVEN_ARTIFACT_PATTERN, block);
            if (groupId != null && artifactId != null) {
                String version = extractFirst(MAVEN_VERSION_PATTERN, block);
                String scope = extractFirst(MAVEN_SCOPE_PATTERN, block);
                deps.add(new DependencyInfo(
                        "Maven",
                        groupId.trim() + ":" + artifactId.trim(),
                        version != null ? version.trim() : "managed",
                        scope != null ? scope.trim() : "compile"
                ));
            }
        }
        return deps;
    }

    private List<DependencyInfo> parsePackageJson(String content) {
        List<DependencyInfo> deps = new ArrayList<>();
        try {
            JsonNode root = jsonMapper.readTree(content);
            readJsonDeps(root.path("dependencies"), "runtime", deps);
            readJsonDeps(root.path("devDependencies"), "dev", deps);
        } catch (Exception ignored) {
            return List.of();
        }
        return deps;
    }

    private static void readJsonDeps(JsonNode node, String scope, List<DependencyInfo> out) {
        if (!node.isObject()) {
            return;
        }
        Iterator<Map.Entry<String, JsonNode>> fields = node.properties().iterator();
        while (fields.hasNext()) {
            Map.Entry<String, JsonNode> entry = fields.next();
            out.add(new DependencyInfo("npm", entry.getKey(), entry.getValue().asString(""), scope));
        }
    }

    private List<DependencyInfo> parseRequirementsTxt(String content) {
        List<DependencyInfo> deps = new ArrayList<>();
        for (String rawLine : content.lines().toList()) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("-")) {
                continue;
            }
            Matcher m = PYTHON_REQ_PATTERN.matcher(line);
            if (m.find()) {
                String version = m.group(3) != null ? m.group(2) + m.group(3) : "unspecified";
                deps.add(new DependencyInfo("PyPI", m.group(1), version, "runtime"));
            }
        }
        return deps;
    }

    private List<DependencyInfo> parseGoMod(String content) {
        List<DependencyInfo> deps = new ArrayList<>();
        for (String rawLine : content.lines().toList()) {
            String line = rawLine.trim();
            if (line.isEmpty() || line.startsWith("//")) {
                continue;
            }
            Matcher m = GO_REQ_PATTERN.matcher(line);
            if (m.find()) {
                deps.add(new DependencyInfo("Go", m.group(1), m.group(2), "runtime"));
            }
        }
        return deps;
    }

    private static String extractFirst(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group(1) : null;
    }
}
