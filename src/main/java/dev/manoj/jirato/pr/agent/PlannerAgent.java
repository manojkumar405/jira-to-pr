package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.ArrayList;

@Component
public class PlannerAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(PlannerAgent.class);

    private final AgentOrchestrator orchestrator;

    public PlannerAgent(AgentOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @Override
    public AgentType getType() {
        return AgentType.PLANNER;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("PlannerAgent: Creating implementation plan");

        String research = context.getResearchSummary();
        if (research == null) {
            research = "No research data available";
        }

        // Get feedback from previous review if available
        String feedback = "";
        if (!context.getReviewFeedback().isEmpty()) {
            ReviewResult lastReview = context.getReviewFeedback().get(context.getReviewFeedback().size() - 1);
            feedback = "\n\nPrevious review feedback: " + lastReview.getFeedback();
        }

        // Build project-specific customization
        String projectCustomization = CustomizationPromptBuilder.buildGlobalSection(context);
        String architectureRules = CustomizationPromptBuilder.buildArchitectureSection(context);
        String repoInfo = CustomizationPromptBuilder.buildRepositoryInfoSection(context);
        String promptOverride = CustomizationPromptBuilder.getPromptOverride(context, "planner");

        String baseSystemPrompt = """
                You are a senior software architect. Create a detailed implementation plan for a Jira ticket.
                The plan should include:
                1. Technical specification
                2. File changes needed
                3. Acceptance criteria
                4. Test strategy
                5. Potential risks
                
                Format the plan in a structured way that can be converted to HTML.
                """;

        String systemPrompt = promptOverride.isBlank()
                ? baseSystemPrompt
                : baseSystemPrompt + "\n\n" + promptOverride;
        systemPrompt = systemPrompt + projectCustomization + architectureRules + repoInfo;

        String userPrompt = """
                Based on the following research summary, create a detailed implementation plan:
                
                %s
                
                %s
                """.formatted(research, feedback);

        String planContent = orchestrator.chat(systemPrompt, userPrompt);

        // Parse the plan content into a PlanDocument
        PlanDocument plan = new PlanDocument();
        plan.setTitle("Implementation Plan for " + (context.getJiraDetails() != null ? context.getJiraDetails().getKey() : "Unknown"));
        plan.setDescription(planContent);
        plan.setTechnicalSpec(planContent);
        plan.setFileChanges(new ArrayList<>());
        plan.setAcceptanceCriteria(new ArrayList<>());
        plan.setTestStrategy("Unit tests, integration tests, and mock tests for 100% coverage");
        plan.setRisks(new ArrayList<>());

        // Generate HTML content
        plan.setHtmlContent(generateHtml(plan));

        context.setPlan(plan);
        log.info("PlannerAgent: Plan created");
    }

    private String generateHtml(PlanDocument plan) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html>\n<html>\n<head>\n");
        html.append("<title>").append(plan.getTitle()).append("</title>\n");
        html.append("<style>\n");
        html.append("body { font-family: Arial, sans-serif; margin: 40px; line-height: 1.6; }\n");
        html.append("h1 { color: #333; border-bottom: 2px solid #007bff; padding-bottom: 10px; }\n");
        html.append("h2 { color: #555; margin-top: 30px; }\n");
        html.append(".section { margin: 20px 0; padding: 15px; background: #f9f9f9; border-left: 4px solid #007bff; }\n");
        html.append("pre { background: #f4f4f4; padding: 15px; border-radius: 5px; overflow-x: auto; }\n");
        html.append("</style>\n</head>\n<body>\n");
        html.append("<h1>").append(plan.getTitle()).append("</h1>\n");
        html.append("<div class='section'><h2>Description</h2>\n");
        html.append("<p>").append(plan.getDescription()).append("</p></div>\n");
        html.append("<div class='section'><h2>Technical Specification</h2>\n");
        html.append("<pre>").append(plan.getTechnicalSpec()).append("</pre></div>\n");
        html.append("<div class='section'><h2>Test Strategy</h2>\n");
        html.append("<p>").append(plan.getTestStrategy()).append("</p></div>\n");
        html.append("</body>\n</html>");
        return html.toString();
    }
}
