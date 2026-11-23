package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class CodeReviewAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(CodeReviewAgent.class);

    private final AgentOrchestrator orchestrator;
    private final JiraToPrProperties properties;

    public CodeReviewAgent(AgentOrchestrator orchestrator, JiraToPrProperties properties) {
        this.orchestrator = orchestrator;
        this.properties = properties;
    }

    @Override
    public AgentType getType() {
        return AgentType.CODE_REVIEWER;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("CodeReviewAgent: Reviewing code changes");

        if (context.getCodeChanges().isEmpty()) {
            throw new IllegalStateException("No code changes to review");
        }

        // Build project-specific customization
        String projectCustomization = CustomizationPromptBuilder.buildGlobalSection(context);
        String codingStandards = CustomizationPromptBuilder.buildCodingStandardsSection(context);
        String codeReviewConfig = CustomizationPromptBuilder.buildCodeReviewSection(context);
        String promptOverride = CustomizationPromptBuilder.getPromptOverride(context, "codereviewer");

        String baseSystemPrompt = """
                You are a senior code reviewer. Review the following code changes for:
                1. Code quality and best practices
                2. Security vulnerabilities
                3. Performance issues
                4. Test coverage
                
                Provide:
                CONFIDENCE: <score 0-100>
                STATUS: <APPROVED|FEEDBACK|REJECTED>
                FEEDBACK: <detailed feedback>
                """;

        String systemPrompt = promptOverride.isBlank()
                ? baseSystemPrompt
                : baseSystemPrompt + "\n\n" + promptOverride;
        systemPrompt = systemPrompt + projectCustomization + codingStandards + codeReviewConfig;

        StringBuilder codeChanges = new StringBuilder();
        for (FileChange change : context.getCodeChanges()) {
            codeChanges.append("File: ").append(change.getFilePath()).append("\n");
            codeChanges.append(change.getContent()).append("\n\n");
        }

        String reviewResponse = orchestrator.chat(systemPrompt, codeChanges.toString());

        // Parse response
        int confidence = parseConfidence(reviewResponse);
        ReviewStatus status = parseStatus(reviewResponse);
        String feedback = parseFeedback(reviewResponse);

        ReviewResult result = new ReviewResult();
        result.setConfidenceScore(confidence);
        result.setStatus(status);
        result.setFeedback(feedback);
        result.setReviewer("CodeReviewAgent");
        result.setReviewedContent(codeChanges.toString());

        context.getReviewFeedback().add(result);

        log.info("CodeReviewAgent: Review complete - confidence: {}, status: {}", confidence, status);
    }

    private int parseConfidence(String response) {
        try {
            String[] lines = response.split("\n");
            for (String line : lines) {
                if (line.trim().startsWith("CONFIDENCE:")) {
                    return Integer.parseInt(line.trim().replace("CONFIDENCE:", "").trim());
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse confidence: {}", e.getMessage());
        }
        return properties.getWorkflow().getConfidenceThreshold() - 1;
    }

    private ReviewStatus parseStatus(String response) {
        String[] lines = response.split("\n");
        for (String line : lines) {
            if (line.trim().startsWith("STATUS:")) {
                String value = line.trim().replace("STATUS:", "").trim();
                try {
                    return ReviewStatus.valueOf(value);
                } catch (IllegalArgumentException e) {
                    log.warn("Invalid status: {}", value);
                }
            }
        }
        return ReviewStatus.FEEDBACK;
    }

    private String parseFeedback(String response) {
        String[] lines = response.split("\n");
        StringBuilder feedback = new StringBuilder();
        boolean inFeedback = false;
        for (String line : lines) {
            if (line.trim().startsWith("FEEDBACK:")) {
                inFeedback = true;
                feedback.append(line.trim().replace("FEEDBACK:", "").trim());
            } else if (inFeedback) {
                feedback.append("\n").append(line);
            }
        }
        return feedback.toString().isEmpty() ? response : feedback.toString();
    }
}
