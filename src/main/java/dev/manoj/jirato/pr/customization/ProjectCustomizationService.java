package dev.manoj.jirato.pr.customization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;
import org.yaml.snakeyaml.LoaderOptions;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Orchestrates the layered customization ingestion pipeline.
 *
 * Markdown documentation files are the primary customization source — teams document
 * their rules in human-readable Markdown (CONTRIBUTING.md, CODING_STANDARDS.md, etc.)
 * without learning a YAML schema. YAML remains available as an override for advanced
 * use cases where exact control is needed.
 *
 * Ingestion order (lowest to highest priority):
 *
 * 1. AUTO_DETECTED — reads existing project files (pom.xml, package.json, checkstyle.xml, etc.)
 * 2. AI_GENERATED — AI scans the repo and suggests rules (optional, requires AI provider)
 * 3. REMOTE_CONFIG — fetched from HTTP endpoint or Confluence (optional, requires URL)
 * 4. YAML_FILE — loaded from .jira-to-pr.yml in the repo (optional, advanced overrides)
 * 5. MARKDOWN_FILE — parses Markdown docs (CONTRIBUTING.md, CODING_STANDARDS.md, etc.) — primary source
 *
 * Each layer fills in what the previous layers missed, so teams never need to
 * write a config file from scratch. Markdown rules override YAML, which overrides
 * auto-detected rules.
 */
@Service
public class ProjectCustomizationService {

    private static final Logger log = LoggerFactory.getLogger(ProjectCustomizationService.class);
    private static final String CONFIG_FILE_NAME = ".jira-to-pr.yml";

    private final AutoDetectionService autoDetectionService;
    private final RepoAnalyzerAgent repoAnalyzerAgent;
    private final MarkdownIngestionService markdownIngestionService;
    private final RemoteConfigService remoteConfigService;
    private final CustomizationMerger merger;

    public ProjectCustomizationService(
            AutoDetectionService autoDetectionService,
            RepoAnalyzerAgent repoAnalyzerAgent,
            MarkdownIngestionService markdownIngestionService,
            RemoteConfigService remoteConfigService,
            CustomizationMerger merger) {
        this.autoDetectionService = autoDetectionService;
        this.repoAnalyzerAgent = repoAnalyzerAgent;
        this.markdownIngestionService = markdownIngestionService;
        this.remoteConfigService = remoteConfigService;
        this.merger = merger;
    }

    /**
     * Load customization using the full layered ingestion pipeline (all sources).
     *
     * @param repositoryPath the path to the project repository
     * @return merged ProjectCustomization from all available sources
     */
    public ProjectCustomization loadCustomization(String repositoryPath) {
        return loadCustomization(repositoryPath, null, false, null);
    }

    /**
     * Load customization using the full layered ingestion pipeline.
     *
     * @param repositoryPath the path to the project repository
     * @param remoteConfigUrl optional URL to fetch remote config from
     * @param useAiAnalysis whether to use AI-powered repo analysis
     * @return merged ProjectCustomization from all available sources
     */
    public ProjectCustomization loadCustomization(String repositoryPath, String remoteConfigUrl, boolean useAiAnalysis) {
        return loadCustomization(repositoryPath, remoteConfigUrl, useAiAnalysis, null);
    }

    /**
     * Load customization from specific sources only, skipping the full pipeline.
     *
     * This method allows direct access to any customization source without running
     * the entire ingestion pipeline. For example, a team can use only YAML, only
     * Markdown, only AI analysis, or only remote config — or any combination.
     *
     * If sources is null or empty, the full pipeline runs (all sources).
     *
     * @param repositoryPath the path to the project repository
     * @param remoteConfigUrl optional URL to fetch remote config from
     * @param useAiAnalysis whether to use AI-powered repo analysis
     * @param sources specific sources to load from (null = all sources)
     * @return merged ProjectCustomization from the specified sources
     */
    public ProjectCustomization loadCustomization(
            String repositoryPath,
            String remoteConfigUrl,
            boolean useAiAnalysis,
            Set<CustomizationSource> sources) {

        if (repositoryPath == null || repositoryPath.isBlank()) {
            log.info("No repository path provided; using default customization");
            return new ProjectCustomization();
        }

        Path repoPath = Paths.get(repositoryPath).normalize();

        if (sources != null && !sources.isEmpty()) {
            log.info("Loading customization from specific sources: {}", sources);
        } else {
            log.info("Loading customization for repository: {} (all sources)", repoPath);
        }

        List<CustomizationMerger.CustomizationEntry> entries = new ArrayList<>();

        boolean useAll = (sources == null || sources.isEmpty());

        // Auto-detect from existing project files
        if (useAll || sources.contains(CustomizationSource.AUTO_DETECTED)) {
            log.info("Auto-detecting from project files...");
            ProjectCustomization autoDetected = autoDetectionService.detect(repoPath);
            if (!autoDetected.isEmpty()) {
                entries.add(new CustomizationMerger.CustomizationEntry(autoDetected, CustomizationSource.AUTO_DETECTED));
                log.info("  → Auto-detected {} fields", countFields(autoDetected));
            }
        }

        // AI-powered analysis
        if (useAiAnalysis && (useAll || sources.contains(CustomizationSource.AI_GENERATED))) {
            log.info("AI-powered repository analysis...");
            try {
                ProjectCustomization aiGenerated = repoAnalyzerAgent.analyze(repoPath);
                if (!aiGenerated.isEmpty()) {
                    entries.add(new CustomizationMerger.CustomizationEntry(aiGenerated, CustomizationSource.AI_GENERATED));
                    log.info("  → AI generated {} fields", countFields(aiGenerated));
                }
            } catch (Exception e) {
                log.warn("  → AI analysis failed: {}", e.getMessage());
            }
        }

        // Remote config
        if (remoteConfigUrl != null && !remoteConfigUrl.isBlank() && (useAll || sources.contains(CustomizationSource.REMOTE_CONFIG))) {
            log.info("Fetching remote config from: {}", remoteConfigUrl);
            ProjectCustomization remote = remoteConfigService.fetchFromUrl(remoteConfigUrl);
            if (!remote.isEmpty()) {
                entries.add(new CustomizationMerger.CustomizationEntry(remote, CustomizationSource.REMOTE_CONFIG));
                log.info("  → Remote config has {} fields", countFields(remote));
            }
        }

        // YAML file
        if (useAll || sources.contains(CustomizationSource.YAML_FILE)) {
            log.info("Checking for .jira-to-pr.yml...");
            Path configPath = findConfigFile(repoPath);
            if (configPath != null) {
                ProjectCustomization yamlCustomization = parseConfigFile(configPath);
                if (!yamlCustomization.isEmpty()) {
                    entries.add(new CustomizationMerger.CustomizationEntry(yamlCustomization, CustomizationSource.YAML_FILE));
                    log.info("  → YAML file has {} fields", countFields(yamlCustomization));
                }
            }
        }

        // Parse Markdown documentation files
        if (useAll || sources.contains(CustomizationSource.MARKDOWN_FILE)) {
            log.info("Parsing Markdown documentation files...");
            ProjectCustomization markdownCustomization = markdownIngestionService.parse(repoPath);
            if (!markdownCustomization.isEmpty()) {
                entries.add(new CustomizationMerger.CustomizationEntry(markdownCustomization, CustomizationSource.MARKDOWN_FILE));
                log.info("  → Markdown files contributed {} fields", countFields(markdownCustomization));
            }
        }

        // Merge all layers
        ProjectCustomization merged = merger.merge(entries);
        log.info("Customization loaded from {} sources, {} total fields populated",
            entries.size(), countFields(merged));

        return merged;
    }

    /**
     * Auto-detect customization from project files only (no AI, no remote, no YAML).
     * Used by the `jira-to-pr detect` CLI command.
     */
    public ProjectCustomization autoDetect(String repositoryPath) {
        if (repositoryPath == null || repositoryPath.isBlank()) {
            return new ProjectCustomization();
        }
        return autoDetectionService.detect(Paths.get(repositoryPath));
    }

    /**
     * AI-powered analysis only. Used by the `jira-to-pr onboard` CLI command.
     */
    public ProjectCustomization aiAnalyze(String repositoryPath) {
        if (repositoryPath == null || repositoryPath.isBlank()) {
            return new ProjectCustomization();
        }
        return repoAnalyzerAgent.analyze(Paths.get(repositoryPath));
    }

    /**
     * Fetch remote config only. Used by the API endpoint.
     */
    public ProjectCustomization fetchRemote(String url) {
        return remoteConfigService.fetchFromUrl(url);
    }

    /**
     * Parse Markdown documentation files only. Used by the `jira-to-pr markdown` CLI command.
     */
    public ProjectCustomization parseMarkdown(String repositoryPath) {
        if (repositoryPath == null || repositoryPath.isBlank()) {
            return new ProjectCustomization();
        }
        return markdownIngestionService.parse(Paths.get(repositoryPath));
    }

    /**
     * Search for .jira-to-pr.yml starting from the given path and moving up to parent directories.
     */
    private Path findConfigFile(Path startPath) {
        Path current = startPath.normalize();

        while (current != null) {
            Path configFile = current.resolve(CONFIG_FILE_NAME);
            if (Files.exists(configFile)) {
                log.info("Found project customization at: {}", configFile);
                return configFile;
            }
            current = current.getParent();
        }

        return null;
    }

    /**
     * Parse the YAML config file into a ProjectCustomization object.
     */
    private ProjectCustomization parseConfigFile(Path configPath) {
        try (FileInputStream fis = new FileInputStream(configPath.toFile())) {
            LoaderOptions loaderOptions = new LoaderOptions();
            loaderOptions.setMaxAliasesForCollections(500);
            Yaml yaml = new Yaml(new Constructor(ProjectCustomization.class, loaderOptions));
            ProjectCustomization customization = yaml.load(fis);

            if (customization == null) {
                log.warn("Empty .jira-to-pr.yml at {}", configPath);
                return new ProjectCustomization();
            }

            log.info("Loaded YAML customization for project: {}", customization.getProjectName() != null
                    ? customization.getProjectName()
                    : "unnamed");

            return customization;
        } catch (Exception e) {
            log.error("Failed to parse .jira-to-pr.yml at {}: {}", configPath, e.getMessage());
            return new ProjectCustomization();
        }
    }

    /**
     * Create an empty (default) customization.
     */
    public ProjectCustomization emptyCustomization() {
        return new ProjectCustomization();
    }

    private int countFields(ProjectCustomization customization) {
        int count = 0;
        if (customization.getProjectName() != null && !customization.getProjectName().isBlank()) count++;
        if (customization.getCodingStandards().getStyleGuide() != null) count++;
        if (customization.getCodingStandards().getFormattingRules() != null) count++;
        if (customization.getCodingStandards().getMaxLineLength() != null) count++;
        if (!customization.getCodingStandards().getBannedPatterns().isEmpty()) count++;
        if (customization.getArchitectureRules().getLayerStructure() != null) count++;
        if (!customization.getArchitectureRules().getAllowedDependencies().isEmpty()) count++;
        if (customization.getTestConfig().getFramework() != null) count++;
        if (customization.getTestConfig().getMockStrategy() != null) count++;
        if (!customization.getIgnorePatterns().isEmpty()) count++;
        if (customization.getRepositoryInfo().getBuildTool() != null) count++;
        if (customization.getRepositoryInfo().getPrimaryLanguage() != null) count++;
        return count;
    }
}
