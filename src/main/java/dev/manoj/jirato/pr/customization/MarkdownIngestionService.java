package dev.manoj.jirato.pr.customization;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Parses Markdown documentation files to extract project customization rules.
 *
 * Many teams already document their coding standards, contribution guidelines,
 * architecture decisions, and test strategies in Markdown files. This service
 * reads those files and maps their content into a {@link ProjectCustomization}
 * object without requiring teams to learn YAML syntax.
 *
 * Supported files (searched in repo root and common subdirectories):
 * - CONTRIBUTING.md — contribution guidelines, coding standards, PR process
 * - CODING_STANDARDS.md — naming conventions, formatting rules, banned patterns
 * - DEVELOPMENT.md — setup instructions, architecture overview, tech stack
 * - ARCHITECTURE.md — layer structure, design patterns, dependencies
 * - CODE_REVIEW.md — review checklist, focus areas, security checks
 * - TESTING.md — test strategy, coverage thresholds, test frameworks
 * - README.md — project description, tech stack hints
 * - .github/PULL_REQUEST_TEMPLATE.md — PR template and branch strategy
 *
 * Parsing strategy:
 * 1. Read all supported Markdown files
 * 2. Extract sections by heading level (#, ##, ###)
 * 3. Map sections to customization fields using keyword matching
 * 4. Combine results from all files into a single ProjectCustomization
 */
@Service
public class MarkdownIngestionService {

    private static final Logger log = LoggerFactory.getLogger(MarkdownIngestionService.class);

    /** Common Markdown filenames to search for, in priority order. */
    private static final List<String> SUPPORTED_FILES = Arrays.asList(
        "CONTRIBUTING.md",
        "CODING_STANDARDS.md",
        "CODINGSTYLE.md",
        "CODE_STYLE.md",
        "DEVELOPMENT.md",
        "DEVELOPER_GUIDE.md",
        "ARCHITECTURE.md",
        "DESIGN.md",
        "CODE_REVIEW.md",
        "REVIEW_CHECKLIST.md",
        "TESTING.md",
        "TEST_STRATEGY.md",
        "README.md",
        "STYLEGUIDE.md",
        "STYLE_GUIDE.md"
    );

    /** Section keywords mapped to customization fields. */
    private static final Map<String, List<String>> SECTION_KEYWORDS = new HashMap<>();

    static {
        // Coding standards sections
        SECTION_KEYWORDS.put("coding_standards", Arrays.asList(
            "coding standard", "coding style", "code style", "style guide",
            "naming convention", "naming rules", "formatting", "format rules",
            "indentation", "line length", "max line", "import order", "imports",
            "banned pattern", "forbidden", "prohibited", "do not use",
            "required annotation", "must use", "always use"
        ));

        // Architecture sections
        SECTION_KEYWORDS.put("architecture", Arrays.asList(
            "architecture", "layer structure", "layering", "package structure",
            "dependency rule", "dependency injection", "design pattern",
            "framework convention", "spring convention", "database convention",
            "naming database", "api convention", "rest convention", "endpoint",
            "security requirement", "security rule", "authentication", "authorization",
            "allowed dependency", "banned dependency", "forbidden dependency"
        ));

        // Test sections
        SECTION_KEYWORDS.put("testing", Arrays.asList(
            "test strategy", "testing", "unit test", "integration test",
            "mock strategy", "mocking", "coverage", "coverage threshold",
            "test framework", "junit", "mockito", "test naming",
            "test annotation", "test structure", "test organization"
        ));

        // Code review sections
        SECTION_KEYWORDS.put("code_review", Arrays.asList(
            "code review", "review checklist", "review process", "review rule",
            "review focus", "review area", "security check", "performance check",
            "style check", "quality check", "confidence score", "review threshold"
        ));

        // PR process sections
        SECTION_KEYWORDS.put("pr_process", Arrays.asList(
            "pull request", "pr process", "pr template", "branch strategy",
            "branch naming", "git flow", "merge strategy", "ci/cd", "pipeline",
            "build tool", "package manager"
        ));

        // General instructions
        SECTION_KEYWORDS.put("general", Arrays.asList(
            "contribution guideline", "contributing", "how to contribute",
            "getting started", "setup", "prerequisite", "requirement",
            "overview", "description", "project description", "about"
        ));
    }

    /**
     * Parse all Markdown files in the repository and extract customization rules.
     *
     * @param repoPath the path to the project repository root
     * @return ProjectCustomization populated with rules extracted from Markdown files
     */
    public ProjectCustomization parse(Path repoPath) {
        if (repoPath == null || !Files.exists(repoPath)) {
            log.warn("Repository path does not exist: {}", repoPath);
            return new ProjectCustomization();
        }

        log.info("Scanning for Markdown documentation files in: {}", repoPath);

        ProjectCustomization customization = new ProjectCustomization();
        List<Path> foundFiles = findMarkdownFiles(repoPath);

        if (foundFiles.isEmpty()) {
            log.info("No Markdown documentation files found");
            return customization;
        }

        log.info("Found {} Markdown files to parse", foundFiles.size());

        // Collect all content by category
        Map<String, StringBuilder> categoryContent = new HashMap<>();
        categoryContent.put("coding_standards", new StringBuilder());
        categoryContent.put("architecture", new StringBuilder());
        categoryContent.put("testing", new StringBuilder());
        categoryContent.put("code_review", new StringBuilder());
        categoryContent.put("pr_process", new StringBuilder());
        categoryContent.put("general", new StringBuilder());

        for (Path file : foundFiles) {
            try {
                String content = Files.readString(file);
                log.info("  Parsing: {} ({} bytes)", file.getFileName(), content.length());
                parseFile(content, categoryContent);
            } catch (IOException e) {
                log.warn("  Failed to read {}: {}", file.getFileName(), e.getMessage());
            }
        }

        // Map extracted content to ProjectCustomization fields
        populateCustomization(customization, categoryContent);

        int fieldCount = countPopulatedFields(customization);
        log.info("Extracted {} customization fields from {} Markdown files", fieldCount, foundFiles.size());

        return customization;
    }

    /**
     * Find all supported Markdown files in the repository.
     */
    private List<Path> findMarkdownFiles(Path repoPath) {
        List<Path> found = new ArrayList<>();

        // Check repo root
        for (String filename : SUPPORTED_FILES) {
            Path file = repoPath.resolve(filename);
            if (Files.exists(file)) {
                found.add(file);
            }
        }

        // Check .github directory for PR templates
        Path githubDir = repoPath.resolve(".github");
        if (Files.exists(githubDir)) {
            for (String filename : Arrays.asList("PULL_REQUEST_TEMPLATE.md", "CONTRIBUTING.md")) {
                Path file = githubDir.resolve(filename);
                if (Files.exists(file)) {
                    found.add(file);
                }
            }
        }

        // Check docs directory
        Path docsDir = repoPath.resolve("docs");
        if (Files.exists(docsDir)) {
            try {
                Files.walk(docsDir, 1)
                    .filter(p -> p.toString().toLowerCase().endsWith(".md"))
                    .filter(Files::isRegularFile)
                    .forEach(found::add);
            } catch (IOException e) {
                log.warn("Failed to scan docs directory: {}", e.getMessage());
            }
        }

        return found;
    }

    /**
     * Parse a Markdown file and categorize its content by section keywords.
     */
    private void parseFile(String content, Map<String, StringBuilder> categoryContent) {
        // Extract sections with their headings
        List<Section> sections = extractSections(content);

        for (Section section : sections) {
            // Determine which category this section belongs to
            String category = categorizeSection(section.heading);
            if (category != null) {
                StringBuilder sb = categoryContent.get(category);
                if (sb.length() > 0) {
                    sb.append("\n\n");
                }
                sb.append(section.content.trim());
            }
        }
    }

    /**
     * Extract sections from Markdown content based on headings.
     */
    private List<Section> extractSections(String content) {
        List<Section> sections = new ArrayList<>();
        Pattern headingPattern = Pattern.compile("^(#{1,6})\\s+(.+)$", Pattern.MULTILINE);

        String[] lines = content.split("\n");
        StringBuilder currentContent = new StringBuilder();
        String currentHeading = "";

        for (String line : lines) {
            Matcher matcher = headingPattern.matcher(line);
            if (matcher.matches()) {
                // Save previous section
                if (!currentHeading.isEmpty()) {
                    sections.add(new Section(currentHeading, currentContent.toString()));
                }
                currentHeading = matcher.group(2).trim();
                currentContent = new StringBuilder();
            } else {
                currentContent.append(line).append("\n");
            }
        }

        // Save last section
        if (!currentHeading.isEmpty()) {
            sections.add(new Section(currentHeading, currentContent.toString()));
        }

        // If no headings found, treat entire content as a single section
        if (sections.isEmpty()) {
            sections.add(new Section("(untitled)", content));
        }

        return sections;
    }

    /**
     * Categorize a section heading based on keyword matching.
     */
    private String categorizeSection(String heading) {
        String lower = heading.toLowerCase();

        for (Map.Entry<String, List<String>> entry : SECTION_KEYWORDS.entrySet()) {
            for (String keyword : entry.getValue()) {
                if (lower.contains(keyword)) {
                    return entry.getKey();
                }
            }
        }

        return null;
    }

    /**
     * Populate ProjectCustomization fields from categorized Markdown content.
     */
    private void populateCustomization(ProjectCustomization customization,
                                        Map<String, StringBuilder> categoryContent) {
        String general = categoryContent.get("general").toString().trim();
        String coding = categoryContent.get("coding_standards").toString().trim();
        String arch = categoryContent.get("architecture").toString().trim();
        String testing = categoryContent.get("testing").toString().trim();
        String review = categoryContent.get("code_review").toString().trim();
        String prProcess = categoryContent.get("pr_process").toString().trim();

        // Global instructions from general content
        if (!general.isEmpty()) {
            customization.setGlobalInstructions(general);
        }

        // Coding standards
        if (!coding.isEmpty()) {
            customization.getCodingStandards().setStyleGuide(coding);
            // Try to extract specific rules
            extractCodingRules(coding, customization.getCodingStandards());
        }

        // Architecture rules
        if (!arch.isEmpty()) {
            customization.getArchitectureRules().setLayerStructure(arch);
            extractArchitectureRules(arch, customization.getArchitectureRules());
        }

        // Test config
        if (!testing.isEmpty()) {
            customization.getTestConfig().setTestStructure(testing);
            extractTestRules(testing, customization.getTestConfig());
        }

        // Code review config
        if (!review.isEmpty()) {
            customization.getCodeReviewConfig().setFocusAreas(review);
            extractReviewRules(review, customization.getCodeReviewConfig());
        }

        // Repository info from PR process
        if (!prProcess.isEmpty()) {
            extractPrRules(prProcess, customization.getRepositoryInfo());
        }
    }

    /**
     * Extract specific coding rules from Markdown content.
     */
    private void extractCodingRules(String content, ProjectCustomization.CodingStandards standards) {
        // Extract line length
        Pattern lineLengthPattern = Pattern.compile(
            "(?:max(?:imum)?\\s*(?:line\\s*)?length|line\\s*length)\\s*[:=]\\s*(\\d+)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = lineLengthPattern.matcher(content);
        if (matcher.find()) {
            try {
                standards.setMaxLineLength(Integer.parseInt(matcher.group(1)));
            } catch (NumberFormatException ignored) {}
        }

        // Extract method length
        Pattern methodLengthPattern = Pattern.compile(
            "(?:max(?:imum)?\\s*method\\s*length|method\\s*length)\\s*[:=]\\s*(\\d+)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = methodLengthPattern.matcher(content);
        if (matcher.find()) {
            try {
                standards.setMaxMethodLength(Integer.parseInt(matcher.group(1)));
            } catch (NumberFormatException ignored) {}
        }

        // Extract class length
        Pattern classLengthPattern = Pattern.compile(
            "(?:max(?:imum)?\\s*class\\s*length|class\\s*length)\\s*[:=]\\s*(\\d+)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = classLengthPattern.matcher(content);
        if (matcher.find()) {
            try {
                standards.setMaxClassLength(Integer.parseInt(matcher.group(1)));
            } catch (NumberFormatException ignored) {}
        }

        // Extract banned patterns (items in lists with "do not", "never", "banned", "forbidden")
        List<String> banned = extractBannedPatterns(content);
        if (!banned.isEmpty()) {
            standards.setBannedPatterns(banned);
        }

        // Extract naming conventions
        Pattern namingPattern = Pattern.compile(
            "naming\\s+(?:convention|rule|pattern)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = namingPattern.matcher(content);
        if (matcher.find()) {
            standards.setNamingConventions(matcher.group(1).trim());
        }

        // Extract import order
        Pattern importPattern = Pattern.compile(
            "import\\s*(?:order|rule|convention)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = importPattern.matcher(content);
        if (matcher.find()) {
            standards.setImportOrder(matcher.group(1).trim());
        }
    }

    /**
     * Extract banned patterns from Markdown content.
     */
    private List<String> extractBannedPatterns(String content) {
        List<String> banned = new ArrayList<>();
        Pattern bannedPattern = Pattern.compile(
            "^\\s*[-*]\\s+(?:do\\s+not|never|banned|forbidden|prohibited|don't)\\s+(.+)$",
            Pattern.CASE_INSENSITIVE | Pattern.MULTILINE
        );
        Matcher matcher = bannedPattern.matcher(content);
        while (matcher.find()) {
            banned.add(matcher.group(1).trim());
        }
        return banned;
    }

    /**
     * Extract architecture rules from Markdown content.
     */
    private void extractArchitectureRules(String content, ProjectCustomization.ArchitectureRules rules) {
        // Extract dependency rules
        Pattern depPattern = Pattern.compile(
            "dependenc(?:y|ies)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = depPattern.matcher(content);
        if (matcher.find()) {
            rules.setDependencyRules(matcher.group(1).trim());
        }

        // Extract design patterns
        Pattern designPattern = Pattern.compile(
            "design\\s*pattern[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = designPattern.matcher(content);
        if (matcher.find()) {
            rules.setDesignPatterns(matcher.group(1).trim());
        }

        // Extract security requirements
        Pattern securityPattern = Pattern.compile(
            "security[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = securityPattern.matcher(content);
        if (matcher.find()) {
            rules.setSecurityRequirements(matcher.group(1).trim());
        }

        // Extract API conventions
        Pattern apiPattern = Pattern.compile(
            "(?:api|rest|endpoint)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = apiPattern.matcher(content);
        if (matcher.find()) {
            rules.setApiConventions(matcher.group(1).trim());
        }

        // Extract database conventions
        Pattern dbPattern = Pattern.compile(
            "database[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = dbPattern.matcher(content);
        if (matcher.find()) {
            rules.setDatabaseConventions(matcher.group(1).trim());
        }
    }

    /**
     * Extract test rules from Markdown content.
     */
    private void extractTestRules(String content, ProjectCustomization.TestConfig testConfig) {
        // Extract coverage threshold
        Pattern coveragePattern = Pattern.compile(
            "coverage\\s*(?:threshold|target|minimum)?\\s*[:=]?\\s*(\\d+)%?",
            Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = coveragePattern.matcher(content);
        if (matcher.find()) {
            try {
                testConfig.setCoverageThreshold(Double.parseDouble(matcher.group(1)));
            } catch (NumberFormatException ignored) {}
        }

        // Extract test framework
        Pattern frameworkPattern = Pattern.compile(
            "test\\s*framework[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = frameworkPattern.matcher(content);
        if (matcher.find()) {
            testConfig.setFramework(matcher.group(1).trim());
        }

        // Extract mock strategy
        Pattern mockPattern = Pattern.compile(
            "mock(?:ing)?\\s*(?:strategy|approach)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = mockPattern.matcher(content);
        if (matcher.find()) {
            testConfig.setMockStrategy(matcher.group(1).trim());
        }

        // Extract test naming convention
        Pattern namingPattern = Pattern.compile(
            "test\\s*naming[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = namingPattern.matcher(content);
        if (matcher.find()) {
            testConfig.setTestNamingConvention(matcher.group(1).trim());
        }
    }

    /**
     * Extract code review rules from Markdown content.
     */
    private void extractReviewRules(String content, ProjectCustomization.CodeReviewConfig config) {
        // Extract security checks
        Pattern securityPattern = Pattern.compile(
            "security\\s*(?:check|scan|review)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = securityPattern.matcher(content);
        if (matcher.find()) {
            config.setSecurityChecks(matcher.group(1).trim());
        }

        // Extract performance checks
        Pattern perfPattern = Pattern.compile(
            "performance\\s*(?:check|review)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = perfPattern.matcher(content);
        if (matcher.find()) {
            config.setPerformanceChecks(matcher.group(1).trim());
        }

        // Extract style checks
        Pattern stylePattern = Pattern.compile(
            "style\\s*(?:check|review)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = stylePattern.matcher(content);
        if (matcher.find()) {
            config.setStyleChecks(matcher.group(1).trim());
        }

        // Extract banned patterns
        List<String> banned = extractBannedPatterns(content);
        if (!banned.isEmpty()) {
            config.setBannedPatterns(banned);
        }
    }

    /**
     * Extract PR process rules from Markdown content.
     */
    private void extractPrRules(String content, ProjectCustomization.RepositoryInfo info) {
        // Extract branch strategy
        Pattern branchPattern = Pattern.compile(
            "branch\\s*(?:strategy|naming|convention)[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        Matcher matcher = branchPattern.matcher(content);
        if (matcher.find()) {
            info.setBranchStrategy(matcher.group(1).trim());
        }

        // Extract PR template
        Pattern prPattern = Pattern.compile(
            "pull\\s*request[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = prPattern.matcher(content);
        if (matcher.find()) {
            info.setPrTemplate(matcher.group(1).trim());
        }

        // Extract CI/CD pipeline
        Pattern ciPattern = Pattern.compile(
            "(?:ci/cd|pipeline|continuous\\s*(?:integration|delivery))[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = ciPattern.matcher(content);
        if (matcher.find()) {
            info.setCiCdPipeline(matcher.group(1).trim());
        }

        // Extract build tool
        Pattern buildPattern = Pattern.compile(
            "build\\s*tool[^\\n]*\\n((?:[^\\n]*\\n)*)",
            Pattern.CASE_INSENSITIVE
        );
        matcher = buildPattern.matcher(content);
        if (matcher.find()) {
            info.setBuildTool(matcher.group(1).trim());
        }
    }

    /**
     * Count the number of populated fields in a ProjectCustomization.
     */
    private int countPopulatedFields(ProjectCustomization customization) {
        int count = 0;
        if (customization.getGlobalInstructions() != null && !customization.getGlobalInstructions().isBlank()) count++;
        if (customization.getCodingStandards().getStyleGuide() != null) count++;
        if (customization.getCodingStandards().getNamingConventions() != null) count++;
        if (customization.getCodingStandards().getMaxLineLength() != null) count++;
        if (!customization.getCodingStandards().getBannedPatterns().isEmpty()) count++;
        if (customization.getArchitectureRules().getLayerStructure() != null) count++;
        if (customization.getArchitectureRules().getDependencyRules() != null) count++;
        if (customization.getTestConfig().getTestStructure() != null) count++;
        if (customization.getTestConfig().getCoverageThreshold() != null) count++;
        if (customization.getCodeReviewConfig().getFocusAreas() != null) count++;
        if (customization.getRepositoryInfo().getBranchStrategy() != null) count++;
        if (customization.getRepositoryInfo().getPrTemplate() != null) count++;
        return count;
    }

    /**
     * Simple data class to hold a Markdown section.
     */
    private static class Section {
        final String heading;
        final String content;

        Section(String heading, String content) {
            this.heading = heading;
            this.content = content;
        }
    }
}
