package dev.manoj.jirato.pr.customization;

import dev.manoj.jirato.pr.agent.AiProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.LoaderOptions;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * AI-powered repository analyzer that scans a project's structure and code patterns
 * to generate suggested customization rules.
 *
 * This is the engine behind the `jira-to-pr onboard` CLI command — it asks the AI
 * to analyze the repo and produce a .jira-to-pr.yml suggestion for human review.
 */
@Service
public class RepoAnalyzerAgent {

    private static final Logger log = LoggerFactory.getLogger(RepoAnalyzerAgent.class);

    private final AiProvider aiProvider;

    public RepoAnalyzerAgent(AiProvider aiProvider) {
        this.aiProvider = aiProvider;
    }

    /**
     * Analyze a repository and generate suggested customization.
     *
     * @param repoPath path to the repository
     * @return suggested ProjectCustomization based on AI analysis
     */
    public ProjectCustomization analyze(Path repoPath) {
        if (repoPath == null || !Files.exists(repoPath)) {
            log.warn("Repository path does not exist: {}", repoPath);
            return new ProjectCustomization();
        }

        log.info("AI-powered repository analysis started for: {}", repoPath);

        // Gather repository information
        RepoInfo info = gatherRepoInfo(repoPath);

        // Build the prompt for the AI
        String prompt = buildAnalysisPrompt(info);

        // Ask the AI to generate customization suggestions
        try {
            String systemPrompt = "You are a senior software architect. Analyze the provided repository information and generate a .jira-to-pr.yml configuration. Output ONLY valid YAML, no markdown fences, no explanations.";
            String yamlContent = aiProvider.chat(systemPrompt, prompt);
            if (yamlContent != null) {
                yamlContent = yamlContent.trim();
                // Remove markdown code fences if present
                if (yamlContent.startsWith("```yaml")) {
                    yamlContent = yamlContent.substring(7);
                } else if (yamlContent.startsWith("```")) {
                    yamlContent = yamlContent.substring(3);
                }
                if (yamlContent.endsWith("```")) {
                    yamlContent = yamlContent.substring(0, yamlContent.length() - 3);
                }
                yamlContent = yamlContent.trim();

                return parseYaml(yamlContent);
            }
        } catch (Exception e) {
            log.error("AI analysis failed: {}", e.getMessage());
        }

        log.warn("AI analysis returned no results; falling back to empty customization");
        return new ProjectCustomization();
    }

    /**
     * Gather information about the repository structure and content.
     */
    private RepoInfo gatherRepoInfo(Path repoPath) {
        RepoInfo info = new RepoInfo();

        // List top-level directories
        try {
            if (Files.isDirectory(repoPath)) {
                info.topLevelDirs = Files.list(repoPath)
                    .filter(Files::isDirectory)
                    .map(p -> p.getFileName().toString())
                    .filter(name -> !name.equals(".git") && !name.equals("node_modules") && !name.equals("target") && !name.equals("dist"))
                    .collect(Collectors.toList());
            }
        } catch (Exception e) {
            // Ignore
        }

        // List key config files
        List<String> configFiles = new ArrayList<>();
        String[] possibleConfigs = {
            "pom.xml", "build.gradle", "build.gradle.kts",
            "package.json", "tsconfig.json", ".eslintrc", ".eslintrc.json", ".prettierrc",
            "pyproject.toml", "setup.py", "setup.cfg", ".flake8",
            ".editorconfig", ".gitignore", "checkstyle.xml", "spotbugs.xml", "pmd.xml",
            "sonar-project.properties", "Makefile", "Dockerfile", "docker-compose.yml",
            ".github/workflows", ".gitlab-ci.yml", "Jenkinsfile"
        };
        for (String config : possibleConfigs) {
            Path configPath = repoPath.resolve(config);
            if (Files.exists(configPath)) {
                configFiles.add(config);
                // Try to read the content for small files
                try {
                    if (Files.isRegularFile(configPath)) {
                        long size = Files.size(configPath);
                        if (size < 50_000) { // 50KB limit
                            info.configContents.put(config, Files.readString(configPath));
                        } else {
                            info.configContents.put(config, "(File too large: " + size + " bytes)");
                        }
                    }
                } catch (Exception e) {
                    // Ignore
                }
            }
        }
        info.configFiles = configFiles;

        // Sample a few source files to understand coding patterns
        sampleSourceFiles(repoPath, info);

        // Check for README
        Path readme = repoPath.resolve("README.md");
        if (!Files.exists(readme)) {
            readme = repoPath.resolve("README");
        }
        if (Files.exists(readme)) {
            try {
                info.readmeContent = Files.readString(readme);
                if (info.readmeContent.length() > 10_000) {
                    info.readmeContent = info.readmeContent.substring(0, 10_000) + "\n...(truncated)";
                }
            } catch (Exception e) {
                // Ignore
            }
        }

        return info;
    }

    /**
     * Sample a few source files to understand coding patterns.
     */
    private void sampleSourceFiles(Path repoPath, RepoInfo info) {
        List<Path> sourceDirs = new ArrayList<>();

        // Java source dirs
        Path javaSrc = repoPath.resolve("src").resolve("main").resolve("java");
        if (Files.exists(javaSrc)) {
            sourceDirs.add(javaSrc);
        }

        // TypeScript/JavaScript source dirs
        for (String dir : new String[]{"src", "lib", "app"}) {
            Path tsSrc = repoPath.resolve(dir);
            if (Files.exists(tsSrc)) {
                sourceDirs.add(tsSrc);
            }
        }

        // Python source dirs
        for (String dir : new String[]{"src", "lib"}) {
            Path pySrc = repoPath.resolve(dir);
            if (Files.exists(pySrc)) {
                sourceDirs.add(pySrc);
            }
        }

        // Sample up to 5 files
        final int[] count = {0};
        for (Path sourceDir : sourceDirs) {
            if (count[0] >= 5) break;
            try {
                Files.walk(sourceDir, 2)
                    .filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString();
                        return name.endsWith(".java") || name.endsWith(".ts") ||
                               name.endsWith(".js") || name.endsWith(".py");
                    })
                    .limit(2)
                    .forEach(p -> {
                        try {
                            String content = Files.readString(p);
                            if (content.length() > 3_000) {
                                content = content.substring(0, 3_000) + "\n...(truncated)";
                            }
                            info.sampledFiles.put(sourceDir.relativize(p).toString(), content);
                            count[0]++;
                        } catch (Exception e) {
                            // Ignore
                        }
                    });
            } catch (Exception e) {
                // Ignore
            }
        }
    }

    /**
     * Build the analysis prompt for the AI.
     */
    private String buildAnalysisPrompt(RepoInfo info) {
        StringBuilder sb = new StringBuilder();
        sb.append("Analyze the following repository and generate a .jira-to-pr.yml configuration.\n\n");

        sb.append("## Repository Structure\n");
        sb.append("Top-level directories: ").append(String.join(", ", info.topLevelDirs)).append("\n\n");

        sb.append("## Configuration Files Found\n");
        sb.append(String.join(", ", info.configFiles)).append("\n\n");

        if (!info.configContents.isEmpty()) {
            sb.append("## Configuration File Contents\n");
            for (var entry : info.configContents.entrySet()) {
                sb.append("### ").append(entry.getKey()).append("\n```\n");
                sb.append(entry.getValue()).append("\n```\n\n");
            }
        }

        if (info.readmeContent != null && !info.readmeContent.isBlank()) {
            sb.append("## README\n```\n").append(info.readmeContent).append("\n```\n\n");
        }

        if (!info.sampledFiles.isEmpty()) {
            sb.append("## Sample Source Files\n");
            for (var entry : info.sampledFiles.entrySet()) {
                sb.append("### ").append(entry.getKey()).append("\n```\n");
                sb.append(entry.getValue()).append("\n```\n\n");
            }
        }

        sb.append("## Task\n");
        sb.append("Based on the above information, generate a .jira-to-pr.yml that:\n");
        sb.append("1. Defines coding standards matching the project's existing style\n");
        sb.append("2. Captures architecture rules and package structure\n");
        sb.append("3. Configures test framework settings\n");
        sb.append("4. Sets code review focus areas\n");
        sb.append("5. Lists ignore patterns from .gitignore\n");
        sb.append("6. Includes repository metadata (language, build tool, CI/CD)\n\n");
        sb.append("Output ONLY valid YAML. No markdown fences, no explanations.\n");

        return sb.toString();
    }

    /**
     * Parse YAML string into ProjectCustomization.
     */
    private ProjectCustomization parseYaml(String yamlContent) {
        try {
            LoaderOptions loaderOptions = new LoaderOptions();
            loaderOptions.setMaxAliasesForCollections(500);
            Yaml yaml = new Yaml(new Constructor(ProjectCustomization.class, loaderOptions));

            try (ByteArrayInputStream bais = new ByteArrayInputStream(yamlContent.getBytes(StandardCharsets.UTF_8))) {
                ProjectCustomization customization = yaml.load(bais);
                if (customization == null) {
                    return new ProjectCustomization();
                }
                log.info("AI-generated customization for project: {}",
                    customization.getProjectName() != null ? customization.getProjectName() : "unnamed");
                return customization;
            }
        } catch (Exception e) {
            log.error("Failed to parse AI-generated YAML: {}", e.getMessage());
            return new ProjectCustomization();
        }
    }

    /**
     * Holds gathered information about a repository.
     */
    private static class RepoInfo {
        List<String> topLevelDirs = new ArrayList<>();
        List<String> configFiles = new ArrayList<>();
        java.util.Map<String, String> configContents = new java.util.LinkedHashMap<>();
        String readmeContent;
        java.util.Map<String, String> sampledFiles = new java.util.LinkedHashMap<>();
    }
}
