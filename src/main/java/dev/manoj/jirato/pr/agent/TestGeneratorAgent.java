package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.customization.CustomizationPromptBuilder;
import dev.manoj.jirato.pr.model.*;
import dev.manoj.jirato.pr.service.CoverageAnalyzer;
import dev.manoj.jirato.pr.service.FileSystemService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;

@Component
public class TestGeneratorAgent implements Agent {

    private static final Logger log = LoggerFactory.getLogger(TestGeneratorAgent.class);

    private final AgentOrchestrator orchestrator;
    private final FileSystemService fileSystemService;
    private final CoverageAnalyzer coverageAnalyzer;

    public TestGeneratorAgent(AgentOrchestrator orchestrator,
                              FileSystemService fileSystemService,
                              CoverageAnalyzer coverageAnalyzer) {
        this.orchestrator = orchestrator;
        this.fileSystemService = fileSystemService;
        this.coverageAnalyzer = coverageAnalyzer;
    }

    @Override
    public AgentType getType() {
        return AgentType.TEST_GENERATOR;
    }

    @Override
    public void execute(WorkflowContext context) {
        log.info("TestGeneratorAgent: Generating tests");

        PlanDocument plan = context.getPlan();
        if (plan == null) {
            throw new IllegalStateException("No plan available for test generation");
        }

        // Build project-specific customization
        String projectCustomization = CustomizationPromptBuilder.buildGlobalSection(context);
        String testConfig = CustomizationPromptBuilder.buildTestConfigSection(context);
        String codingStandards = CustomizationPromptBuilder.buildCodingStandardsSection(context);
        String promptOverride = CustomizationPromptBuilder.getPromptOverride(context, "testgenerator");

        String baseSystemPrompt = """
                You are a QA engineer. Generate comprehensive unit tests, integration tests, and mock tests
                for the following code changes. Target 100% code coverage.
                Include edge cases, error handling, and boundary conditions.
                """;

        String systemPrompt = promptOverride.isBlank()
                ? baseSystemPrompt
                : baseSystemPrompt + "\n\n" + promptOverride;
        systemPrompt = systemPrompt + projectCustomization + testConfig + codingStandards;

        String userPrompt = """
                Code changes:
                %s
                
                Generate tests for each changed file.
                """.formatted(context.getCodeChanges());

        String testCode = orchestrator.chat(systemPrompt, userPrompt);

        // Write test files
        // TODO: Parse test code and write to appropriate test files

        // Run tests and analyze coverage
        TestReport report = new TestReport();
        report.setTotalTests(0);
        report.setPassedTests(0);
        report.setFailedTests(0);
        report.setCoveragePercentage(0.0);
        // TODO: Run actual tests and populate report

        context.setTestResults(report);
        log.info("TestGeneratorAgent: Test generation complete");
    }
}
