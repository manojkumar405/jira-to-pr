package dev.manoj.jirato.pr.customization;

/**
 * Enumerates the sources from which project customization can be loaded.
 * Used by the CustomizationMerger to determine priority when layering multiple sources.
 *
 * Priority order (highest to lowest):
 * CLI_WIZARD > MARKDOWN_FILE > YAML_FILE > REMOTE_CONFIG > AI_GENERATED > AUTO_DETECTED
 *
 * Markdown files are the primary customization source — teams document their rules in
 * human-readable Markdown (CONTRIBUTING.md, CODING_STANDARDS.md, etc.) without learning
 * a YAML schema. YAML remains available as an override for advanced use cases.
 */
public enum CustomizationSource {

    /**
     * Auto-detected from existing project files (pom.xml, package.json, checkstyle.xml, etc.).
     * Lowest priority — serves as the baseline.
     */
    AUTO_DETECTED(0),

    /**
     * AI-generated suggestion after scanning the repository structure and code patterns.
     */
    AI_GENERATED(1),

    /**
     * Fetched from a remote config server, Confluence page, or Git repo URL.
     */
    REMOTE_CONFIG(2),

    /**
     * Loaded from .jira-to-pr.yml in the repository.
     * Use for advanced overrides — Markdown is the primary customization method.
     */
    YAML_FILE(3),

    /**
     * Parsed from Markdown documentation files (CONTRIBUTING.md, CODING_STANDARDS.md, etc.).
     * Primary customization source — teams document rules in human-readable Markdown
     * without learning YAML syntax. Higher priority than YAML for overrides.
     */
    MARKDOWN_FILE(4),

    /**
     * Generated via interactive CLI wizard (jira-to-pr init).
     * Highest priority — user-intent overrides everything.
     */
    CLI_WIZARD(5);

    private final int priority;

    CustomizationSource(int priority) {
        this.priority = priority;
    }

    public int getPriority() {
        return priority;
    }
}
