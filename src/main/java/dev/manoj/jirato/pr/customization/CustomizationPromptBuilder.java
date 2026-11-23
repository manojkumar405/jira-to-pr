package dev.manoj.jirato.pr.customization;

import dev.manoj.jirato.pr.model.WorkflowContext;

/**
 * Helper to build project-specific prompt sections from ProjectCustomization.
 * Each agent calls the appropriate method to get a formatted string to append
 * to its system prompt.
 */
public final class CustomizationPromptBuilder {

    private CustomizationPromptBuilder() {
        // Utility class
    }

    /**
     * Build a project-specific prompt section for any agent.
     * Includes global instructions, coding standards, architecture rules, and exceptions.
     */
    public static String buildGlobalSection(WorkflowContext context) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null || custom.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();

        if (custom.getGlobalInstructions() != null && !custom.getGlobalInstructions().isBlank()) {
            sb.append("\n\n=== Project-Specific Instructions ===\n");
            sb.append(custom.getGlobalInstructions());
        }

        if (custom.getProjectName() != null && !custom.getProjectName().isBlank()) {
            sb.append("\n\nProject: ").append(custom.getProjectName());
            if (custom.getDescription() != null && !custom.getDescription().isBlank()) {
                sb.append("\nDescription: ").append(custom.getDescription());
            }
        }

        if (!custom.getIgnorePatterns().isEmpty()) {
            sb.append("\n\nDo NOT modify files matching these patterns:\n");
            for (String pattern : custom.getIgnorePatterns()) {
                sb.append("- ").append(pattern).append("\n");
            }
        }

        if (!custom.getExceptionRules().isEmpty()) {
            sb.append("\n\nExceptions to standard rules:\n");
            for (ProjectCustomization.ExceptionRule rule : custom.getExceptionRules()) {
                sb.append("- Rule: ").append(rule.getRule());
                if (rule.getReason() != null && !rule.getReason().isBlank()) {
                    sb.append(" (Reason: ").append(rule.getReason()).append(")");
                }
                if (!rule.getAffectedFiles().isEmpty()) {
                    sb.append(" [Files: ").append(String.join(", ", rule.getAffectedFiles())).append("]");
                }
                if (!rule.getAffectedPackages().isEmpty()) {
                    sb.append(" [Packages: ").append(String.join(", ", rule.getAffectedPackages())).append("]");
                }
                sb.append("\n");
            }
        }

        return sb.toString();
    }

    /**
     * Build coding standards section for Executor and Code Reviewer agents.
     */
    public static String buildCodingStandardsSection(WorkflowContext context) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null) {
            return "";
        }

        ProjectCustomization.CodingStandards cs = custom.getCodingStandards();
        StringBuilder sb = new StringBuilder();

        boolean hasContent = false;

        if (cs.getStyleGuide() != null && !cs.getStyleGuide().isBlank()) {
            sb.append("\n\nStyle Guide:\n").append(cs.getStyleGuide());
            hasContent = true;
        }
        if (cs.getNamingConventions() != null && !cs.getNamingConventions().isBlank()) {
            sb.append("\n\nNaming Conventions:\n").append(cs.getNamingConventions());
            hasContent = true;
        }
        if (cs.getFormattingRules() != null && !cs.getFormattingRules().isBlank()) {
            sb.append("\n\nFormatting Rules:\n").append(cs.getFormattingRules());
            hasContent = true;
        }
        if (cs.getDocumentationRequirements() != null && !cs.getDocumentationRequirements().isBlank()) {
            sb.append("\n\nDocumentation Requirements:\n").append(cs.getDocumentationRequirements());
            hasContent = true;
        }
        if (cs.getImportOrder() != null && !cs.getImportOrder().isBlank()) {
            sb.append("\n\nImport Order:\n").append(cs.getImportOrder());
            hasContent = true;
        }
        if (cs.getMaxLineLength() != null) {
            sb.append("\nMax line length: ").append(cs.getMaxLineLength());
            hasContent = true;
        }
        if (cs.getMaxMethodLength() != null) {
            sb.append("\nMax method length: ").append(cs.getMaxMethodLength()).append(" lines");
            hasContent = true;
        }
        if (cs.getMaxClassLength() != null) {
            sb.append("\nMax class length: ").append(cs.getMaxClassLength()).append(" lines");
            hasContent = true;
        }
        if (!cs.getBannedPatterns().isEmpty()) {
            sb.append("\n\nBanned code patterns:\n");
            for (String pattern : cs.getBannedPatterns()) {
                sb.append("- ").append(pattern).append("\n");
            }
            hasContent = true;
        }
        if (!cs.getRequiredAnnotations().isEmpty()) {
            sb.append("\n\nRequired annotations:\n");
            for (String annotation : cs.getRequiredAnnotations()) {
                sb.append("- ").append(annotation).append("\n");
            }
            hasContent = true;
        }

        return hasContent ? "\n\n=== Coding Standards ===" + sb : "";
    }

    /**
     * Build architecture rules section for Planner and Executor agents.
     */
    public static String buildArchitectureSection(WorkflowContext context) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null) {
            return "";
        }

        ProjectCustomization.ArchitectureRules ar = custom.getArchitectureRules();
        StringBuilder sb = new StringBuilder();

        boolean hasContent = false;

        if (ar.getLayerStructure() != null && !ar.getLayerStructure().isBlank()) {
            sb.append("\n\nLayer Structure:\n").append(ar.getLayerStructure());
            hasContent = true;
        }
        if (ar.getDependencyRules() != null && !ar.getDependencyRules().isBlank()) {
            sb.append("\n\nDependency Rules:\n").append(ar.getDependencyRules());
            hasContent = true;
        }
        if (ar.getDesignPatterns() != null && !ar.getDesignPatterns().isBlank()) {
            sb.append("\n\nDesign Patterns:\n").append(ar.getDesignPatterns());
            hasContent = true;
        }
        if (ar.getFrameworkConventions() != null && !ar.getFrameworkConventions().isBlank()) {
            sb.append("\n\nFramework Conventions:\n").append(ar.getFrameworkConventions());
            hasContent = true;
        }
        if (ar.getDatabaseConventions() != null && !ar.getDatabaseConventions().isBlank()) {
            sb.append("\n\nDatabase Conventions:\n").append(ar.getDatabaseConventions());
            hasContent = true;
        }
        if (ar.getApiConventions() != null && !ar.getApiConventions().isBlank()) {
            sb.append("\n\nAPI Conventions:\n").append(ar.getApiConventions());
            hasContent = true;
        }
        if (ar.getSecurityRequirements() != null && !ar.getSecurityRequirements().isBlank()) {
            sb.append("\n\nSecurity Requirements:\n").append(ar.getSecurityRequirements());
            hasContent = true;
        }
        if (!ar.getAllowedDependencies().isEmpty()) {
            sb.append("\n\nAllowed dependencies:\n");
            for (String dep : ar.getAllowedDependencies()) {
                sb.append("- ").append(dep).append("\n");
            }
            hasContent = true;
        }
        if (!ar.getBannedDependencies().isEmpty()) {
            sb.append("\n\nBanned dependencies:\n");
            for (String dep : ar.getBannedDependencies()) {
                sb.append("- ").append(dep).append("\n");
            }
            hasContent = true;
        }
        if (!ar.getPackageStructure().isEmpty()) {
            sb.append("\n\nPackage structure:\n");
            for (String pkg : ar.getPackageStructure()) {
                sb.append("- ").append(pkg).append("\n");
            }
            hasContent = true;
        }

        return hasContent ? "\n\n=== Architecture Rules ===" + sb : "";
    }

    /**
     * Build test configuration section for TestGenerator agent.
     */
    public static String buildTestConfigSection(WorkflowContext context) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null) {
            return "";
        }

        ProjectCustomization.TestConfig tc = custom.getTestConfig();
        StringBuilder sb = new StringBuilder();

        boolean hasContent = false;

        if (tc.getFramework() != null && !tc.getFramework().isBlank()) {
            sb.append("\n\nTest Framework: ").append(tc.getFramework());
            hasContent = true;
        }
        if (tc.getTestNamingConvention() != null && !tc.getTestNamingConvention().isBlank()) {
            sb.append("\n\nTest Naming Convention:\n").append(tc.getTestNamingConvention());
            hasContent = true;
        }
        if (tc.getMockStrategy() != null && !tc.getMockStrategy().isBlank()) {
            sb.append("\n\nMock Strategy:\n").append(tc.getMockStrategy());
            hasContent = true;
        }
        if (tc.getCoverageThreshold() != null) {
            sb.append("\n\nCoverage threshold: ").append(tc.getCoverageThreshold()).append("%");
            hasContent = true;
        }
        if (Boolean.TRUE.equals(tc.getRequireIntegrationTests())) {
            sb.append("\nIntegration tests are required.");
            hasContent = true;
        }
        if (Boolean.TRUE.equals(tc.getRequireUnitTests())) {
            sb.append("\nUnit tests are required.");
            hasContent = true;
        }
        if (!tc.getTestAnnotations().isEmpty()) {
            sb.append("\n\nRequired test annotations:\n");
            for (String ann : tc.getTestAnnotations()) {
                sb.append("- @").append(ann).append("\n");
            }
            hasContent = true;
        }
        if (tc.getTestStructure() != null && !tc.getTestStructure().isBlank()) {
            sb.append("\n\nTest Structure:\n").append(tc.getTestStructure());
            hasContent = true;
        }

        return hasContent ? "\n\n=== Test Configuration ===" + sb : "";
    }

    /**
     * Build code review configuration section for CodeReview agent.
     */
    public static String buildCodeReviewSection(WorkflowContext context) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null) {
            return "";
        }

        ProjectCustomization.CodeReviewConfig crc = custom.getCodeReviewConfig();
        StringBuilder sb = new StringBuilder();

        boolean hasContent = false;

        if (crc.getFocusAreas() != null && !crc.getFocusAreas().isBlank()) {
            sb.append("\n\nFocus Areas:\n").append(crc.getFocusAreas());
            hasContent = true;
        }
        if (crc.getSecurityChecks() != null && !crc.getSecurityChecks().isBlank()) {
            sb.append("\n\nSecurity Checks:\n").append(crc.getSecurityChecks());
            hasContent = true;
        }
        if (crc.getPerformanceChecks() != null && !crc.getPerformanceChecks().isBlank()) {
            sb.append("\n\nPerformance Checks:\n").append(crc.getPerformanceChecks());
            hasContent = true;
        }
        if (crc.getStyleChecks() != null && !crc.getStyleChecks().isBlank()) {
            sb.append("\n\nStyle Checks:\n").append(crc.getStyleChecks());
            hasContent = true;
        }
        if (crc.getMinConfidenceScore() != null) {
            sb.append("\n\nMinimum confidence score: ").append(crc.getMinConfidenceScore());
            hasContent = true;
        }
        if (!crc.getRequiredChecks().isEmpty()) {
            sb.append("\n\nRequired checks:\n");
            for (String check : crc.getRequiredChecks()) {
                sb.append("- ").append(check).append("\n");
            }
            hasContent = true;
        }
        if (!crc.getBannedPatterns().isEmpty()) {
            sb.append("\n\nBanned patterns in code review:\n");
            for (String pattern : crc.getBannedPatterns()) {
                sb.append("- ").append(pattern).append("\n");
            }
            hasContent = true;
        }

        return hasContent ? "\n\n=== Code Review Configuration ===" + sb : "";
    }

    /**
     * Build repository info section for context-aware agents.
     */
    public static String buildRepositoryInfoSection(WorkflowContext context) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null) {
            return "";
        }

        ProjectCustomization.RepositoryInfo ri = custom.getRepositoryInfo();
        StringBuilder sb = new StringBuilder();

        boolean hasContent = false;

        if (ri.getPrimaryLanguage() != null && !ri.getPrimaryLanguage().isBlank()) {
            sb.append("\nPrimary language: ").append(ri.getPrimaryLanguage());
            hasContent = true;
        }
        if (ri.getBuildTool() != null && !ri.getBuildTool().isBlank()) {
            sb.append("\nBuild tool: ").append(ri.getBuildTool());
            hasContent = true;
        }
        if (ri.getPackageManager() != null && !ri.getPackageManager().isBlank()) {
            sb.append("\nPackage manager: ").append(ri.getPackageManager());
            hasContent = true;
        }
        if (ri.getCiCdPipeline() != null && !ri.getCiCdPipeline().isBlank()) {
            sb.append("\nCI/CD pipeline: ").append(ri.getCiCdPipeline());
            hasContent = true;
        }
        if (ri.getBranchStrategy() != null && !ri.getBranchStrategy().isBlank()) {
            sb.append("\nBranch strategy: ").append(ri.getBranchStrategy());
            hasContent = true;
        }
        if (ri.getPrTemplate() != null && !ri.getPrTemplate().isBlank()) {
            sb.append("\nPR template:\n").append(ri.getPrTemplate());
            hasContent = true;
        }

        return hasContent ? "\n\n=== Repository Info ===" + sb : "";
    }

    /**
     * Get the prompt override for a specific agent, if defined.
     */
    public static String getPromptOverride(WorkflowContext context, String agentName) {
        ProjectCustomization custom = context.getProjectCustomization();
        if (custom == null || custom.getPromptOverrides() == null) {
            return "";
        }

        ProjectCustomization.PromptOverrides po = custom.getPromptOverrides();
        switch (agentName.toLowerCase()) {
            case "researcher": return po.getResearcher() != null ? po.getResearcher() : "";
            case "planner": return po.getPlanner() != null ? po.getPlanner() : "";
            case "reviewer": return po.getReviewer() != null ? po.getReviewer() : "";
            case "executor": return po.getExecutor() != null ? po.getExecutor() : "";
            case "testgenerator": return po.getTestGenerator() != null ? po.getTestGenerator() : "";
            case "codereviewer": return po.getCodeReviewer() != null ? po.getCodeReviewer() : "";
            case "prcreator": return po.getPrCreator() != null ? po.getPrCreator() : "";
            default: return "";
        }
    }
}
