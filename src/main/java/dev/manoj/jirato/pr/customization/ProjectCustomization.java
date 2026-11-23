package dev.manoj.jirato.pr.customization;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents project-specific customization loaded from .jira-to-pr.yml.
 * Allows any project to override agent prompts, define coding standards,
 * architecture rules, test strategies, and exceptions to default behavior.
 */
public class ProjectCustomization {

    private String projectName;
    private String description;

    // Coding standards enforced by agents
    private CodingStandards codingStandards = new CodingStandards();

    // Architecture rules and constraints
    private ArchitectureRules architectureRules = new ArchitectureRules();

    // Prompt overrides for specific agents
    private PromptOverrides promptOverrides = new PromptOverrides();

    // Test configuration
    private TestConfig testConfig = new TestConfig();

    // Code review specific rules
    private CodeReviewConfig codeReviewConfig = new CodeReviewConfig();

    // Patterns to ignore (files, directories, etc.)
    private List<String> ignorePatterns = new ArrayList<>();

    // Exceptions to standard rules
    private List<ExceptionRule> exceptionRules = new ArrayList<>();

    // Custom instructions appended to all agent prompts
    private String globalInstructions;

    // Repository metadata
    private RepositoryInfo repositoryInfo = new RepositoryInfo();

    // --- Getters and Setters ---

    public String getProjectName() {
        return projectName;
    }

    public void setProjectName(String projectName) {
        this.projectName = projectName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public CodingStandards getCodingStandards() {
        return codingStandards;
    }

    public void setCodingStandards(CodingStandards codingStandards) {
        this.codingStandards = codingStandards;
    }

    public ArchitectureRules getArchitectureRules() {
        return architectureRules;
    }

    public void setArchitectureRules(ArchitectureRules architectureRules) {
        this.architectureRules = architectureRules;
    }

    public PromptOverrides getPromptOverrides() {
        return promptOverrides;
    }

    public void setPromptOverrides(PromptOverrides promptOverrides) {
        this.promptOverrides = promptOverrides;
    }

    public TestConfig getTestConfig() {
        return testConfig;
    }

    public void setTestConfig(TestConfig testConfig) {
        this.testConfig = testConfig;
    }

    public CodeReviewConfig getCodeReviewConfig() {
        return codeReviewConfig;
    }

    public void setCodeReviewConfig(CodeReviewConfig codeReviewConfig) {
        this.codeReviewConfig = codeReviewConfig;
    }

    public List<String> getIgnorePatterns() {
        return ignorePatterns;
    }

    public void setIgnorePatterns(List<String> ignorePatterns) {
        this.ignorePatterns = ignorePatterns;
    }

    public List<ExceptionRule> getExceptionRules() {
        return exceptionRules;
    }

    public void setExceptionRules(List<ExceptionRule> exceptionRules) {
        this.exceptionRules = exceptionRules;
    }

    public String getGlobalInstructions() {
        return globalInstructions;
    }

    public void setGlobalInstructions(String globalInstructions) {
        this.globalInstructions = globalInstructions;
    }

    public RepositoryInfo getRepositoryInfo() {
        return repositoryInfo;
    }

    public void setRepositoryInfo(RepositoryInfo repositoryInfo) {
        this.repositoryInfo = repositoryInfo;
    }

    // Check if this customization has any meaningful content
    public boolean isEmpty() {
        return (projectName == null || projectName.isBlank())
                && (globalInstructions == null || globalInstructions.isBlank())
                && codingStandards.isEmpty()
                && architectureRules.isEmpty()
                && promptOverrides.isEmpty()
                && testConfig.isEmpty()
                && codeReviewConfig.isEmpty()
                && ignorePatterns.isEmpty()
                && exceptionRules.isEmpty();
    }

    // --- Nested Configuration Classes ---

    public static class CodingStandards {
        private String styleGuide;
        private String namingConventions;
        private String formattingRules;
        private String documentationRequirements;
        private String importOrder;
        private Integer maxLineLength;
        private Integer maxMethodLength;
        private Integer maxClassLength;
        private List<String> bannedPatterns = new ArrayList<>();
        private List<String> requiredAnnotations = new ArrayList<>();

        public boolean isEmpty() {
            return (styleGuide == null || styleGuide.isBlank())
                    && (namingConventions == null || namingConventions.isBlank())
                    && (formattingRules == null || formattingRules.isBlank())
                    && (documentationRequirements == null || documentationRequirements.isBlank())
                    && bannedPatterns.isEmpty()
                    && requiredAnnotations.isEmpty();
        }

        public String getStyleGuide() { return styleGuide; }
        public void setStyleGuide(String styleGuide) { this.styleGuide = styleGuide; }
        public String getNamingConventions() { return namingConventions; }
        public void setNamingConventions(String namingConventions) { this.namingConventions = namingConventions; }
        public String getFormattingRules() { return formattingRules; }
        public void setFormattingRules(String formattingRules) { this.formattingRules = formattingRules; }
        public String getDocumentationRequirements() { return documentationRequirements; }
        public void setDocumentationRequirements(String documentationRequirements) { this.documentationRequirements = documentationRequirements; }
        public String getImportOrder() { return importOrder; }
        public void setImportOrder(String importOrder) { this.importOrder = importOrder; }
        public Integer getMaxLineLength() { return maxLineLength; }
        public void setMaxLineLength(Integer maxLineLength) { this.maxLineLength = maxLineLength; }
        public Integer getMaxMethodLength() { return maxMethodLength; }
        public void setMaxMethodLength(Integer maxMethodLength) { this.maxMethodLength = maxMethodLength; }
        public Integer getMaxClassLength() { return maxClassLength; }
        public void setMaxClassLength(Integer maxClassLength) { this.maxClassLength = maxClassLength; }
        public List<String> getBannedPatterns() { return bannedPatterns; }
        public void setBannedPatterns(List<String> bannedPatterns) { this.bannedPatterns = bannedPatterns; }
        public List<String> getRequiredAnnotations() { return requiredAnnotations; }
        public void setRequiredAnnotations(List<String> requiredAnnotations) { this.requiredAnnotations = requiredAnnotations; }
    }

    public static class ArchitectureRules {
        private String layerStructure;
        private String dependencyRules;
        private String designPatterns;
        private String frameworkConventions;
        private String databaseConventions;
        private String apiConventions;
        private String securityRequirements;
        private List<String> allowedDependencies = new ArrayList<>();
        private List<String> bannedDependencies = new ArrayList<>();
        private List<String> packageStructure = new ArrayList<>();

        public boolean isEmpty() {
            return (layerStructure == null || layerStructure.isBlank())
                    && (dependencyRules == null || dependencyRules.isBlank())
                    && (designPatterns == null || designPatterns.isBlank())
                    && (frameworkConventions == null || frameworkConventions.isBlank())
                    && allowedDependencies.isEmpty()
                    && bannedDependencies.isEmpty()
                    && packageStructure.isEmpty();
        }

        public String getLayerStructure() { return layerStructure; }
        public void setLayerStructure(String layerStructure) { this.layerStructure = layerStructure; }
        public String getDependencyRules() { return dependencyRules; }
        public void setDependencyRules(String dependencyRules) { this.dependencyRules = dependencyRules; }
        public String getDesignPatterns() { return designPatterns; }
        public void setDesignPatterns(String designPatterns) { this.designPatterns = designPatterns; }
        public String getFrameworkConventions() { return frameworkConventions; }
        public void setFrameworkConventions(String frameworkConventions) { this.frameworkConventions = frameworkConventions; }
        public String getDatabaseConventions() { return databaseConventions; }
        public void setDatabaseConventions(String databaseConventions) { this.databaseConventions = databaseConventions; }
        public String getApiConventions() { return apiConventions; }
        public void setApiConventions(String apiConventions) { this.apiConventions = apiConventions; }
        public String getSecurityRequirements() { return securityRequirements; }
        public void setSecurityRequirements(String securityRequirements) { this.securityRequirements = securityRequirements; }
        public List<String> getAllowedDependencies() { return allowedDependencies; }
        public void setAllowedDependencies(List<String> allowedDependencies) { this.allowedDependencies = allowedDependencies; }
        public List<String> getBannedDependencies() { return bannedDependencies; }
        public void setBannedDependencies(List<String> bannedDependencies) { this.bannedDependencies = bannedDependencies; }
        public List<String> getPackageStructure() { return packageStructure; }
        public void setPackageStructure(List<String> packageStructure) { this.packageStructure = packageStructure; }
    }

    public static class PromptOverrides {
        private String researcher;
        private String planner;
        private String reviewer;
        private String executor;
        private String testGenerator;
        private String codeReviewer;
        private String prCreator;

        public boolean isEmpty() {
            return (researcher == null || researcher.isBlank())
                    && (planner == null || planner.isBlank())
                    && (reviewer == null || reviewer.isBlank())
                    && (executor == null || executor.isBlank())
                    && (testGenerator == null || testGenerator.isBlank())
                    && (codeReviewer == null || codeReviewer.isBlank())
                    && (prCreator == null || prCreator.isBlank());
        }

        public String getResearcher() { return researcher; }
        public void setResearcher(String researcher) { this.researcher = researcher; }
        public String getPlanner() { return planner; }
        public void setPlanner(String planner) { this.planner = planner; }
        public String getReviewer() { return reviewer; }
        public void setReviewer(String reviewer) { this.reviewer = reviewer; }
        public String getExecutor() { return executor; }
        public void setExecutor(String executor) { this.executor = executor; }
        public String getTestGenerator() { return testGenerator; }
        public void setTestGenerator(String testGenerator) { this.testGenerator = testGenerator; }
        public String getCodeReviewer() { return codeReviewer; }
        public void setCodeReviewer(String codeReviewer) { this.codeReviewer = codeReviewer; }
        public String getPrCreator() { return prCreator; }
        public void setPrCreator(String prCreator) { this.prCreator = prCreator; }
    }

    public static class TestConfig {
        private String framework;
        private String testNamingConvention;
        private String mockStrategy;
        private Double coverageThreshold;
        private Boolean requireIntegrationTests;
        private Boolean requireUnitTests;
        private List<String> testAnnotations = new ArrayList<>();
        private String testStructure;

        public boolean isEmpty() {
            return (framework == null || framework.isBlank())
                    && (testNamingConvention == null || testNamingConvention.isBlank())
                    && (mockStrategy == null || mockStrategy.isBlank())
                    && (testStructure == null || testStructure.isBlank())
                    && testAnnotations.isEmpty();
        }

        public String getFramework() { return framework; }
        public void setFramework(String framework) { this.framework = framework; }
        public String getTestNamingConvention() { return testNamingConvention; }
        public void setTestNamingConvention(String testNamingConvention) { this.testNamingConvention = testNamingConvention; }
        public String getMockStrategy() { return mockStrategy; }
        public void setMockStrategy(String mockStrategy) { this.mockStrategy = mockStrategy; }
        public Double getCoverageThreshold() { return coverageThreshold; }
        public void setCoverageThreshold(Double coverageThreshold) { this.coverageThreshold = coverageThreshold; }
        public Boolean getRequireIntegrationTests() { return requireIntegrationTests; }
        public void setRequireIntegrationTests(Boolean requireIntegrationTests) { this.requireIntegrationTests = requireIntegrationTests; }
        public Boolean getRequireUnitTests() { return requireUnitTests; }
        public void setRequireUnitTests(Boolean requireUnitTests) { this.requireUnitTests = requireUnitTests; }
        public List<String> getTestAnnotations() { return testAnnotations; }
        public void setTestAnnotations(List<String> testAnnotations) { this.testAnnotations = testAnnotations; }
        public String getTestStructure() { return testStructure; }
        public void setTestStructure(String testStructure) { this.testStructure = testStructure; }
    }

    public static class CodeReviewConfig {
        private String focusAreas;
        private String securityChecks;
        private String performanceChecks;
        private String styleChecks;
        private Integer minConfidenceScore;
        private List<String> requiredChecks = new ArrayList<>();
        private List<String> bannedPatterns = new ArrayList<>();

        public boolean isEmpty() {
            return (focusAreas == null || focusAreas.isBlank())
                    && (securityChecks == null || securityChecks.isBlank())
                    && (performanceChecks == null || performanceChecks.isBlank())
                    && (styleChecks == null || styleChecks.isBlank())
                    && requiredChecks.isEmpty()
                    && bannedPatterns.isEmpty();
        }

        public String getFocusAreas() { return focusAreas; }
        public void setFocusAreas(String focusAreas) { this.focusAreas = focusAreas; }
        public String getSecurityChecks() { return securityChecks; }
        public void setSecurityChecks(String securityChecks) { this.securityChecks = securityChecks; }
        public String getPerformanceChecks() { return performanceChecks; }
        public void setPerformanceChecks(String performanceChecks) { this.performanceChecks = performanceChecks; }
        public String getStyleChecks() { return styleChecks; }
        public void setStyleChecks(String styleChecks) { this.styleChecks = styleChecks; }
        public Integer getMinConfidenceScore() { return minConfidenceScore; }
        public void setMinConfidenceScore(Integer minConfidenceScore) { this.minConfidenceScore = minConfidenceScore; }
        public List<String> getRequiredChecks() { return requiredChecks; }
        public void setRequiredChecks(List<String> requiredChecks) { this.requiredChecks = requiredChecks; }
        public List<String> getBannedPatterns() { return bannedPatterns; }
        public void setBannedPatterns(List<String> bannedPatterns) { this.bannedPatterns = bannedPatterns; }
    }

    public static class ExceptionRule {
        private String rule;
        private String reason;
        private List<String> affectedFiles = new ArrayList<>();
        private List<String> affectedPackages = new ArrayList<>();

        public String getRule() { return rule; }
        public void setRule(String rule) { this.rule = rule; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public List<String> getAffectedFiles() { return affectedFiles; }
        public void setAffectedFiles(List<String> affectedFiles) { this.affectedFiles = affectedFiles; }
        public List<String> getAffectedPackages() { return affectedPackages; }
        public void setAffectedPackages(List<String> affectedPackages) { this.affectedPackages = affectedPackages; }
    }

    public static class RepositoryInfo {
        private String primaryLanguage;
        private String buildTool;
        private String packageManager;
        private String ciCdPipeline;
        private String branchStrategy;
        private String prTemplate;

        public String getPrimaryLanguage() { return primaryLanguage; }
        public void setPrimaryLanguage(String primaryLanguage) { this.primaryLanguage = primaryLanguage; }
        public String getBuildTool() { return buildTool; }
        public void setBuildTool(String buildTool) { this.buildTool = buildTool; }
        public String getPackageManager() { return packageManager; }
        public void setPackageManager(String packageManager) { this.packageManager = packageManager; }
        public String getCiCdPipeline() { return ciCdPipeline; }
        public void setCiCdPipeline(String ciCdPipeline) { this.ciCdPipeline = ciCdPipeline; }
        public String getBranchStrategy() { return branchStrategy; }
        public void setBranchStrategy(String branchStrategy) { this.branchStrategy = branchStrategy; }
        public String getPrTemplate() { return prTemplate; }
        public void setPrTemplate(String prTemplate) { this.prTemplate = prTemplate; }
    }
}
