package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ReviewerAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(ReviewerAgent.class);

    private final AgentOrchestrator orchestrator;
    private final JiraToPrProperties properties;

    public ReviewerAgent(AgentOrchestrator orchestrator, JiraToPrProperties properties) {
        this.orchestrator = orchestrator;
        this.properties = properties;
    }

    @Override
    public AgentType getType() {
        return AgentType.REVIEWER;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("ReviewerAgent: Reviewing plan");

        PlanDocument plan = context.getPlan();
        if (plan == null) {
            throw new IllegalStateException("No plan to review");
        }

        // Build project-specific customization
        String projectCustomization = CustomizationPromptBuilder.buildGlobalSection(context);
        String architectureRules = CustomizationPromptBuilder.buildArchitectureSection(context);
        String promptOverride = CustomizationPromptBuilder.getPromptOverride(context, "reviewer");

        String baseSystemPrompt = """
                You are a senior technical reviewer. Review the following implementation plan and provide:
                1. A confidence score (0-100) indicating how ready this plan is for execution
                2. Detailed feedback on what needs improvement
                3. Whether the plan is APPROVED, needs FEEDBACK, or is REJECTED
                
                Consider:
                - Completeness of the technical specification
                - Clarity of acceptance criteria
                - Feasibility of the implementation approach
                - Test strategy adequacy
                - Risk identification
                
                Respond in the format:
                CONFIDENCE: <score>
                STATUS: <APPROVED|FEEDBACK|REJECTED>
                FEEDBACK: <detailed feedback>
                """;

        String systemPrompt = promptOverride.isBlank()
                ? baseSystemPrompt
                : baseSystemPrompt + "\n\n" + promptOverride;
        systemPrompt = systemPrompt + projectCustomization + architectureRules;

        String userPrompt = "Review this implementation plan:\n\n" + plan.getDescription();

        String reviewResponse = orchestrator.chat(systemPrompt, userPrompt);

        // Parse the response
        int confidence = parseConfidence(reviewResponse);
        ReviewStatus status = parseStatus(reviewResponse);
        String feedback = parseFeedback(reviewResponse);

        // Create review result
        ReviewResult result = new ReviewResult();
        result.setConfidenceScore(confidence);
        result.setStatus(status);
        result.setFeedback(feedback);
        result.setReviewer("ReviewerAgent");
        result.setReviewedContent(plan.getDescription());

        context.getReviewFeedback().add(result);

        log.info("ReviewerAgent: Review complete - confidence: {}, status: {}", confidence, status);
    }

    private int parseConfidence(String response) {
        try {
            String[] lines = response.split("\n");
            for (String line : lines) {
                if (line.trim().startsWith("CONFIDENCE:")) {
                    String value = line.trim().replace("CONFIDENCE:", "").trim();
                    return Integer.parseInt(value);
                }
            }
        } catch (Exception e) {
            log.warn("Failed to parse confidence score: {}", e.getMessage());
        }
        // Default to threshold - 1 to trigger another review iteration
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
