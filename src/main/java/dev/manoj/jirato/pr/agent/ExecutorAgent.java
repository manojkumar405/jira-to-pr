package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import dev.manoj.jirato.pr.service.FileSystemService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

@Component
public class ExecutorAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(ExecutorAgent.class);

    private final AgentOrchestrator orchestrator;
    private final FileSystemService fileSystemService;

    public ExecutorAgent(AgentOrchestrator orchestrator, FileSystemService fileSystemService) {
        this.orchestrator = orchestrator;
        this.fileSystemService = fileSystemService;
    }

    @Override
    public AgentType getType() {
        return AgentType.EXECUTOR;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("ExecutorAgent: Executing plan");

        PlanDocument plan = context.getPlan();
        if (plan == null) {
            throw new IllegalStateException("No plan to execute");
        }

        String feedback = "";
        if (!context.getReviewFeedback().isEmpty()) {
            ReviewResult lastReview = context.getReviewFeedback().get(context.getReviewFeedback().size() - 1);
            feedback = "\n\nPrevious code review feedback: " + lastReview.getFeedback();
        }

        // Build project-specific customization
        String projectCustomization = CustomizationPromptBuilder.buildGlobalSection(context);
        String codingStandards = CustomizationPromptBuilder.buildCodingStandardsSection(context);
        String architectureRules = CustomizationPromptBuilder.buildArchitectureSection(context);
        String repoInfo = CustomizationPromptBuilder.buildRepositoryInfoSection(context);
        String promptOverride = CustomizationPromptBuilder.getPromptOverride(context, "executor");

        String baseSystemPrompt = """
                You are a senior software developer. Implement the code changes based on the following plan.
                Generate the complete file contents for each file that needs to be created or modified.
                Follow best practices and project conventions.
                """;

        String systemPrompt = promptOverride.isBlank()
                ? baseSystemPrompt
                : baseSystemPrompt + "\n\n" + promptOverride;
        systemPrompt = systemPrompt + projectCustomization + codingStandards + architectureRules + repoInfo;

        String userPrompt = """
                Plan:
                %s
                
                %s
                
                Generate the code for each file change.
                """.formatted(plan.getDescription(), feedback);

        String codeChanges = orchestrator.chat(systemPrompt, userPrompt);

        // Apply code changes
        List<FileChangeSpec> specs = plan.getFileChanges();
        for (FileChangeSpec spec : specs) {
            try {
                Path path = Path.of(spec.getFilePath());
                if (spec.getChangeType() == FileChange.ChangeType.DELETE) {
                    fileSystemService.deleteFile(path);
                } else {
                    fileSystemService.writeFile(path, spec.getContent());
                }

                FileChange change = new FileChange();
                change.setFilePath(spec.getFilePath());
                change.setChangeType(spec.getChangeType());
                change.setContent(spec.getContent());
                context.getCodeChanges().add(change);
            } catch (IOException e) {
                log.error("Failed to apply change for {}: {}", spec.getFilePath(), e.getMessage());
            }
        }

        log.info("ExecutorAgent: Execution complete with {} file changes", context.getCodeChanges().size());
    }
}
