package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import dev.manoj.jirato.pr.platform.PlatformAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class ResearcherAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(ResearcherAgent.class);

    private final AgentOrchestrator orchestrator;
    private final PlatformAdapter jiraAdapter;
    private final PlatformAdapter confluenceAdapter;

    public ResearcherAgent(
            AgentOrchestrator orchestrator,
            List<PlatformAdapter> adapters) {
        this.orchestrator = orchestrator;
        this.jiraAdapter = adapters.stream()
                .filter(a -> a.getPlatformType() == PlatformType.JIRA)
                .findFirst()
                .orElse(null);
        this.confluenceAdapter = adapters.stream()
                .filter(a -> a.getPlatformType() == PlatformType.CONFLUENCE)
                .findFirst()
                .orElse(null);
    }

    @Override
    public AgentType getType() {
        return AgentType.RESEARCHER;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("ResearcherAgent: Starting research for Jira ticket");

        // Fetch Jira ticket details
        JiraTicket ticket = new JiraTicket();
        if (jiraAdapter != null && context.getJiraDetails() != null) {
            try {
                Map<String, Object> ticketData = jiraAdapter.fetchTicket(context.getJiraDetails().getKey());
                // Populate ticket from data
                ticket.setKey(context.getJiraDetails().getKey());
                ticket.setSummary(context.getJiraDetails().getSummary());
                ticket.setDescription(context.getJiraDetails().getDescription());
            } catch (Exception e) {
                log.warn("Failed to fetch Jira ticket: {}", e.getMessage());
            }
        }
        context.setJiraDetails(ticket);

        // Search Confluence for related documentation
        StringBuilder researchSummary = new StringBuilder();
        researchSummary.append("Research Summary\n");
        researchSummary.append("================\n\n");
        researchSummary.append("Jira Ticket: ").append(ticket.getKey()).append("\n");
        researchSummary.append("Summary: ").append(ticket.getSummary()).append("\n\n");
        researchSummary.append("Description: ").append(ticket.getDescription()).append("\n\n");

        if (confluenceAdapter != null) {
            try {
                String query = ticket.getSummary() + " " + ticket.getDescription();
                List<Map<String, Object>> results = confluenceAdapter.searchKnowledgeBase(query);
                researchSummary.append("Related Documentation:\n");
                for (Map<String, Object> result : results) {
                    researchSummary.append("- ").append(result.get("title")).append("\n");
                }
            } catch (Exception e) {
                log.warn("Failed to search Confluence: {}", e.getMessage());
            }
        }

        // Use AI to enhance research
        String projectCustomization = CustomizationPromptBuilder.buildGlobalSection(context);
        String promptOverride = CustomizationPromptBuilder.getPromptOverride(context, "researcher");
        String basePrompt = "Analyze the following Jira ticket and provide a structured research summary with key requirements, technical considerations, and potential implementation approaches:";
        String systemPrompt = promptOverride.isBlank()
                ? basePrompt
                : basePrompt + "\n\n" + promptOverride;
        systemPrompt = systemPrompt + projectCustomization;

        String enhancedResearch = orchestrator.chat(systemPrompt, researchSummary.toString());

        context.setResearchSummary(enhancedResearch);
        log.info("ResearcherAgent: Research complete");
    }
}
