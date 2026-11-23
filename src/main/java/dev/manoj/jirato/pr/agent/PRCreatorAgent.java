package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import dev.manoj.jirato.pr.platform.PlatformAdapter;
import dev.manoj.jirato.pr.platform.PlatformAdapterFactory;
import dev.manoj.jirato.pr.service.GitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Component
public class PRCreatorAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(PRCreatorAgent.class);

    private final PlatformAdapterFactory platformAdapterFactory;
    private final GitService gitService;

    public PRCreatorAgent(PlatformAdapterFactory platformAdapterFactory, GitService gitService) {
        this.platformAdapterFactory = platformAdapterFactory;
        this.gitService = gitService;
    }

    @Override
    public AgentType getType() {
        return AgentType.PR_CREATOR;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("PRCreatorAgent: Creating pull request");

        JiraTicket ticket = context.getJiraDetails();
        if (ticket == null) {
            throw new IllegalStateException("No Jira ticket details available");
        }

        String branchName = "feature/" + ticket.getKey().toLowerCase();
        context.setBranchName(branchName);

        Path repoPath = Path.of(context.getRepositoryPath() != null ? context.getRepositoryPath() : ".");

        try {
            // Create branch
            gitService.createBranch(repoPath, branchName);

            // Collect changed files
            List<String> changedFiles = context.getCodeChanges().stream()
                    .map(FileChange::getFilePath)
                    .toList();

            // Add and commit
            if (!changedFiles.isEmpty()) {
                gitService.add(repoPath, changedFiles);
                String commitMessage = ticket.getKey() + ": " + ticket.getSummary();
                gitService.commit(repoPath, commitMessage);
            }

            // Push
            gitService.push(repoPath, branchName);

            // Create PR
            PlatformAdapter adapter = platformAdapterFactory.getAdapter(PlatformType.GITHUB);
            String prTitle = ticket.getKey() + ": " + ticket.getSummary();
            String prDescription = generatePRDescription(ticket, context);
            String prUrl = adapter.createPullRequest(branchName, "main", prTitle, prDescription);

            context.setPrUrl(prUrl);
            log.info("PRCreatorAgent: PR created at {}", prUrl);

        } catch (IOException | InterruptedException e) {
            log.error("PRCreatorAgent: Failed to create PR: {}", e.getMessage());
            throw new RuntimeException("Failed to create PR", e);
        }
    }

    private String generatePRDescription(JiraTicket ticket, WorkflowContext context) {
        StringBuilder description = new StringBuilder();
        description.append("## Jira Ticket\n");
        description.append("- **Key**: ").append(ticket.getKey()).append("\n");
        description.append("- **Summary**: ").append(ticket.getSummary()).append("\n\n");

        description.append("## Description\n");
        description.append(ticket.getDescription()).append("\n\n");

        if (context.getPlan() != null) {
            description.append("## Implementation Plan\n");
            description.append(context.getPlan().getDescription()).append("\n\n");
        }

        description.append("## Changes\n");
        for (FileChange change : context.getCodeChanges()) {
            description.append("- ").append(change.getChangeType()).append(": `").append(change.getFilePath()).append("`\n");
        }

        // Apply project-specific PR template if available
        String repoInfo = CustomizationPromptBuilder.buildRepositoryInfoSection(context);
        if (context.getProjectCustomization() != null
                && context.getProjectCustomization().getRepositoryInfo().getPrTemplate() != null
                && !context.getProjectCustomization().getRepositoryInfo().getPrTemplate().isBlank()) {
            description.append("\n---\n\n");
            description.append(context.getProjectCustomization().getRepositoryInfo().getPrTemplate());
        }

        return description.toString();
    }
}
