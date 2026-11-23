package dev.manoj.jirato.pr.customization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Merges project customization from multiple sources with priority-based layering.
 *
 * Priority order (highest to lowest):
 * CLI_WIZARD > MARKDOWN_FILE > YAML_FILE > REMOTE_CONFIG > AI_GENERATED > AUTO_DETECTED
 *
 * Markdown files are the primary customization source. YAML remains available for
 * advanced overrides but is overridden by Markdown rules.
 *
 * Higher priority sources override lower priority sources field-by-field.
 * Empty/null fields from higher priority sources fall back to lower priority values.
 */
@Service
public class CustomizationMerger {

    private static final Logger log = LoggerFactory.getLogger(CustomizationMerger.class);

    /**
     * A customization entry with its source and priority.
     */
    public static class CustomizationEntry {
        private final ProjectCustomization customization;
        private final CustomizationSource source;

        public CustomizationEntry(ProjectCustomization customization, CustomizationSource source) {
            this.customization = customization;
            this.source = source;
        }

        public ProjectCustomization getCustomization() {
            return customization;
        }

        public CustomizationSource getSource() {
            return source;
        }
    }

    /**
     * Merge multiple customization sources into a single ProjectCustomization.
     * Higher priority sources override lower priority sources field-by-field.
     *
     * @param entries list of customization entries with their sources
     * @return merged ProjectCustomization
     */
    public ProjectCustomization merge(List<CustomizationEntry> entries) {
        if (entries == null || entries.isEmpty()) {
            return new ProjectCustomization();
        }

        // Sort by priority (lowest first, so highest priority overwrites last)
        List<CustomizationEntry> sorted = entries.stream()
            .filter(e -> e.getCustomization() != null && !e.getCustomization().isEmpty())
            .sorted(Comparator.comparingInt(e -> e.getSource().getPriority()))
            .collect(Collectors.toList());

        if (sorted.isEmpty()) {
            return new ProjectCustomization();
        }

        log.info("Merging {} customization sources: {}",
            sorted.size(),
            sorted.stream().map(e -> e.getSource().name()).collect(Collectors.joining(" < ")));

        ProjectCustomization merged = new ProjectCustomization();

        for (CustomizationEntry entry : sorted) {
            mergeInto(merged, entry.getCustomization(), entry.getSource());
        }

        log.info("Merged customization from {} sources, highest priority: {}",
            sorted.size(),
            sorted.get(sorted.size() - 1).getSource().name());

        return merged;
    }

    /**
     * Merge a source customization into the target, field-by-field.
     * Only non-null, non-empty fields from source override the target.
     */
    private void mergeInto(ProjectCustomization target, ProjectCustomization source, CustomizationSource sourceType) {
        // Basic fields
        if (source.getProjectName() != null && !source.getProjectName().isBlank()) {
            target.setProjectName(source.getProjectName());
            log.debug("  {} → projectName: {}", sourceType, source.getProjectName());
        }
        if (source.getDescription() != null && !source.getDescription().isBlank()) {
            target.setDescription(source.getDescription());
        }
        if (source.getGlobalInstructions() != null && !source.getGlobalInstructions().isBlank()) {
            target.setGlobalInstructions(source.getGlobalInstructions());
        }

        // Coding standards
        mergeCodingStandards(target.getCodingStandards(), source.getCodingStandards(), sourceType);

        // Architecture rules
        mergeArchitectureRules(target.getArchitectureRules(), source.getArchitectureRules(), sourceType);

        // Prompt overrides
        mergePromptOverrides(target.getPromptOverrides(), source.getPromptOverrides(), sourceType);

        // Test config
        mergeTestConfig(target.getTestConfig(), source.getTestConfig(), sourceType);

        // Code review config
        mergeCodeReviewConfig(target.getCodeReviewConfig(), source.getCodeReviewConfig(), sourceType);

        // Ignore patterns — append, don't replace
        if (!source.getIgnorePatterns().isEmpty()) {
            List<String> existing = target.getIgnorePatterns();
            for (String pattern : source.getIgnorePatterns()) {
                if (!existing.contains(pattern)) {
                    existing.add(pattern);
                }
            }
        }

        // Exception rules — append
        if (!source.getExceptionRules().isEmpty()) {
            List<ProjectCustomization.ExceptionRule> existing = target.getExceptionRules();
            existing.addAll(source.getExceptionRules());
        }

        // Repository info
        mergeRepositoryInfo(target.getRepositoryInfo(), source.getRepositoryInfo(), sourceType);
    }

    private void mergeCodingStandards(ProjectCustomization.CodingStandards target,
                                       ProjectCustomization.CodingStandards source,
                                       CustomizationSource sourceType) {
        if (source.getStyleGuide() != null && !source.getStyleGuide().isBlank()) {
            target.setStyleGuide(source.getStyleGuide());
        }
        if (source.getNamingConventions() != null && !source.getNamingConventions().isBlank()) {
            target.setNamingConventions(source.getNamingConventions());
        }
        if (source.getFormattingRules() != null && !source.getFormattingRules().isBlank()) {
            target.setFormattingRules(source.getFormattingRules());
        }
        if (source.getDocumentationRequirements() != null && !source.getDocumentationRequirements().isBlank()) {
            target.setDocumentationRequirements(source.getDocumentationRequirements());
        }
        if (source.getImportOrder() != null && !source.getImportOrder().isBlank()) {
            target.setImportOrder(source.getImportOrder());
        }
        if (source.getMaxLineLength() != null) {
            target.setMaxLineLength(source.getMaxLineLength());
        }
        if (source.getMaxMethodLength() != null) {
            target.setMaxMethodLength(source.getMaxMethodLength());
        }
        if (source.getMaxClassLength() != null) {
            target.setMaxClassLength(source.getMaxClassLength());
        }
        if (!source.getBannedPatterns().isEmpty()) {
            target.getBannedPatterns().addAll(source.getBannedPatterns());
        }
        if (!source.getRequiredAnnotations().isEmpty()) {
            target.getRequiredAnnotations().addAll(source.getRequiredAnnotations());
        }
    }

    private void mergeArchitectureRules(ProjectCustomization.ArchitectureRules target,
                                         ProjectCustomization.ArchitectureRules source,
                                         CustomizationSource sourceType) {
        if (source.getLayerStructure() != null && !source.getLayerStructure().isBlank()) {
            target.setLayerStructure(source.getLayerStructure());
        }
        if (source.getDependencyRules() != null && !source.getDependencyRules().isBlank()) {
            target.setDependencyRules(source.getDependencyRules());
        }
        if (source.getDesignPatterns() != null && !source.getDesignPatterns().isBlank()) {
            target.setDesignPatterns(source.getDesignPatterns());
        }
        if (source.getFrameworkConventions() != null && !source.getFrameworkConventions().isBlank()) {
            target.setFrameworkConventions(source.getFrameworkConventions());
        }
        if (source.getDatabaseConventions() != null && !source.getDatabaseConventions().isBlank()) {
            target.setDatabaseConventions(source.getDatabaseConventions());
        }
        if (source.getApiConventions() != null && !source.getApiConventions().isBlank()) {
            target.setApiConventions(source.getApiConventions());
        }
        if (source.getSecurityRequirements() != null && !source.getSecurityRequirements().isBlank()) {
            target.setSecurityRequirements(source.getSecurityRequirements());
        }
        if (!source.getAllowedDependencies().isEmpty()) {
            target.getAllowedDependencies().addAll(source.getAllowedDependencies());
        }
        if (!source.getBannedDependencies().isEmpty()) {
            target.getBannedDependencies().addAll(source.getBannedDependencies());
        }
        if (!source.getPackageStructure().isEmpty()) {
            target.setPackageStructure(source.getPackageStructure());
        }
    }

    private void mergePromptOverrides(ProjectCustomization.PromptOverrides target,
                                       ProjectCustomization.PromptOverrides source,
                                       CustomizationSource sourceType) {
        if (source.getResearcher() != null && !source.getResearcher().isBlank()) {
            target.setResearcher(source.getResearcher());
        }
        if (source.getPlanner() != null && !source.getPlanner().isBlank()) {
            target.setPlanner(source.getPlanner());
        }
        if (source.getReviewer() != null && !source.getReviewer().isBlank()) {
            target.setReviewer(source.getReviewer());
        }
        if (source.getExecutor() != null && !source.getExecutor().isBlank()) {
            target.setExecutor(source.getExecutor());
        }
        if (source.getTestGenerator() != null && !source.getTestGenerator().isBlank()) {
            target.setTestGenerator(source.getTestGenerator());
        }
        if (source.getCodeReviewer() != null && !source.getCodeReviewer().isBlank()) {
            target.setCodeReviewer(source.getCodeReviewer());
        }
        if (source.getPrCreator() != null && !source.getPrCreator().isBlank()) {
            target.setPrCreator(source.getPrCreator());
        }
    }

    private void mergeTestConfig(ProjectCustomization.TestConfig target,
                                  ProjectCustomization.TestConfig source,
                                  CustomizationSource sourceType) {
        if (source.getFramework() != null && !source.getFramework().isBlank()) {
            target.setFramework(source.getFramework());
        }
        if (source.getTestNamingConvention() != null && !source.getTestNamingConvention().isBlank()) {
            target.setTestNamingConvention(source.getTestNamingConvention());
        }
        if (source.getMockStrategy() != null && !source.getMockStrategy().isBlank()) {
            target.setMockStrategy(source.getMockStrategy());
        }
        if (source.getCoverageThreshold() != null) {
            target.setCoverageThreshold(source.getCoverageThreshold());
        }
        if (source.getRequireIntegrationTests() != null) {
            target.setRequireIntegrationTests(source.getRequireIntegrationTests());
        }
        if (source.getRequireUnitTests() != null) {
            target.setRequireUnitTests(source.getRequireUnitTests());
        }
        if (!source.getTestAnnotations().isEmpty()) {
            target.getTestAnnotations().addAll(source.getTestAnnotations());
        }
        if (source.getTestStructure() != null && !source.getTestStructure().isBlank()) {
            target.setTestStructure(source.getTestStructure());
        }
    }

    private void mergeCodeReviewConfig(ProjectCustomization.CodeReviewConfig target,
                                        ProjectCustomization.CodeReviewConfig source,
                                        CustomizationSource sourceType) {
        if (source.getFocusAreas() != null && !source.getFocusAreas().isBlank()) {
            target.setFocusAreas(source.getFocusAreas());
        }
        if (source.getSecurityChecks() != null && !source.getSecurityChecks().isBlank()) {
            target.setSecurityChecks(source.getSecurityChecks());
        }
        if (source.getPerformanceChecks() != null && !source.getPerformanceChecks().isBlank()) {
            target.setPerformanceChecks(source.getPerformanceChecks());
        }
        if (source.getStyleChecks() != null && !source.getStyleChecks().isBlank()) {
            target.setStyleChecks(source.getStyleChecks());
        }
        if (source.getMinConfidenceScore() != null) {
            target.setMinConfidenceScore(source.getMinConfidenceScore());
        }
        if (!source.getRequiredChecks().isEmpty()) {
            target.getRequiredChecks().addAll(source.getRequiredChecks());
        }
        if (!source.getBannedPatterns().isEmpty()) {
            target.getBannedPatterns().addAll(source.getBannedPatterns());
        }
    }

    private void mergeRepositoryInfo(ProjectCustomization.RepositoryInfo target,
                                      ProjectCustomization.RepositoryInfo source,
                                      CustomizationSource sourceType) {
        if (source.getPrimaryLanguage() != null && !source.getPrimaryLanguage().isBlank()) {
            target.setPrimaryLanguage(source.getPrimaryLanguage());
        }
        if (source.getBuildTool() != null && !source.getBuildTool().isBlank()) {
            target.setBuildTool(source.getBuildTool());
        }
        if (source.getPackageManager() != null && !source.getPackageManager().isBlank()) {
            target.setPackageManager(source.getPackageManager());
        }
        if (source.getCiCdPipeline() != null && !source.getCiCdPipeline().isBlank()) {
            target.setCiCdPipeline(source.getCiCdPipeline());
        }
        if (source.getBranchStrategy() != null && !source.getBranchStrategy().isBlank()) {
            target.setBranchStrategy(source.getBranchStrategy());
        }
        if (source.getPrTemplate() != null && !source.getPrTemplate().isBlank()) {
            target.setPrTemplate(source.getPrTemplate());
        }
    }
}
