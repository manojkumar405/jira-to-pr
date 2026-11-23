package dev.manoj.jirato.pr.service;

import dev.manoj.jirato.pr.agent.Agent;
import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.customization.CustomizationSource;
import dev.manoj.jirato.pr.customization.ProjectCustomization;
import dev.manoj.jirato.pr.customization.ProjectCustomizationService;
import dev.manoj.jirato.pr.event.*;
import dev.manoj.jirato.pr.model.*;
import dev.manoj.jirato.pr.platform.PlatformAdapter;
import dev.manoj.jirato.pr.workflow.Workflow;
import dev.manoj.jirato.pr.workflow.WorkflowRepository;
import dev.manoj.jirato.pr.workflow.WorkflowStep;
import dev.manoj.jirato.pr.workflow.WorkflowStepRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class WorkflowService {

    private static final Logger log = LoggerFactory.getLogger(WorkflowService.class);

    private final WorkflowRepository workflowRepository;
    private final WorkflowStepRepository stepRepository;
    private final EventBusService eventBusService;
    private final JiraToPrProperties properties;
    private final ProjectCustomizationService customizationService;
    private final Map<AgentType, Agent> agents;
    private final Map<PlatformType, PlatformAdapter> platformAdapters;

    // In-memory storage for active workflows
    private final Map<UUID, WorkflowContext> activeWorkflows = new ConcurrentHashMap<>();
    private final Map<UUID, AtomicInteger> reviewIterations = new ConcurrentHashMap<>();

    public WorkflowService(
            WorkflowRepository workflowRepository,
            WorkflowStepRepository stepRepository,
            EventBusService eventBusService,
            JiraToPrProperties properties,
            ProjectCustomizationService customizationService,
            List<Agent> agentList,
            List<PlatformAdapter> adapterList) {
        this.workflowRepository = workflowRepository;
        this.stepRepository = stepRepository;
        this.eventBusService = eventBusService;
        this.properties = properties;
        this.customizationService = customizationService;
        this.agents = new ConcurrentHashMap<>();
        this.platformAdapters = new ConcurrentHashMap<>();

        // Register agents by type
        for (Agent agent : agentList) {
            agents.put(agent.getType(), agent);
        }
        // Register platform adapters by type
        for (PlatformAdapter adapter : adapterList) {
            platformAdapters.put(adapter.getPlatformType(), adapter);
        }
    }

    public Workflow startWorkflow(String jiraTicketId, PlatformType platformType) {
        return startWorkflow(jiraTicketId, platformType, null, null, null);
    }

    public Workflow startWorkflow(String jiraTicketId, PlatformType platformType, String repositoryPath) {
        return startWorkflow(jiraTicketId, platformType, repositoryPath, null, null);
    }

    /**
     * Start a workflow with optional customization source filtering.
     *
     * @param jiraTicketId the Jira ticket ID
     * @param platformType the target platform (GitHub, GitLab, Bitbucket)
     * @param repositoryPath the project repository path (optional)
     * @param remoteConfigUrl optional remote config URL (optional)
     * @param customizationSources specific sources to use (null = all sources)
     * @return the created workflow
     */
    public Workflow startWorkflow(
            String jiraTicketId,
            PlatformType platformType,
            String repositoryPath,
            String remoteConfigUrl,
            Set<CustomizationSource> customizationSources) {

        if (workflowRepository.existsByJiraTicketId(jiraTicketId)) {
            throw new IllegalArgumentException("Workflow already exists for ticket: " + jiraTicketId);
        }

        Workflow workflow = new Workflow();
        workflow.setJiraTicketId(jiraTicketId);
        workflow.setPlatformType(platformType);
        workflow.setStatus(WorkflowStatus.CREATED);
        workflow = workflowRepository.save(workflow);

        WorkflowContext context = new WorkflowContext();
        context.setRepositoryPath(repositoryPath);

        // Load project-specific customization — use specific sources if provided, otherwise all sources
        boolean useAiAnalysis = customizationSources != null && customizationSources.contains(CustomizationSource.AI_GENERATED);
        ProjectCustomization customization = customizationService.loadCustomization(
                repositoryPath, remoteConfigUrl, useAiAnalysis, customizationSources);
        context.setProjectCustomization(customization);

        activeWorkflows.put(workflow.getId(), context);
        reviewIterations.put(workflow.getId(), new AtomicInteger(0));

        String sourceInfo = (customizationSources != null)
                ? "sources: " + customizationSources
                : "all sources";
        log.info("Started workflow {} for ticket {} (repo: {}, customization: {}, {})",
                workflow.getId(), jiraTicketId, repositoryPath,
                customization.isEmpty() ? "none" : "loaded", sourceInfo);

        // Trigger research phase
        executeAgent(workflow, AgentType.RESEARCHER, context);

        return workflow;
    }

    public Workflow getWorkflow(UUID workflowId) {
        return workflowRepository.findById(workflowId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow not found: " + workflowId));
    }

    public List<Workflow> listWorkflows() {
        return workflowRepository.findAll();
    }

    public WorkflowContext getWorkflowContext(UUID workflowId) {
        return activeWorkflows.get(workflowId);
    }

    public PlanDocument getPlan(UUID workflowId) {
        WorkflowContext context = activeWorkflows.get(workflowId);
        if (context == null || context.getPlan() == null) {
            throw new IllegalStateException("Plan not available for workflow: " + workflowId);
        }
        return context.getPlan();
    }

    public void cancelWorkflow(UUID workflowId) {
        Workflow workflow = getWorkflow(workflowId);
        workflow.setStatus(WorkflowStatus.CANCELLED);
        workflow.setCompletedAt(LocalDateTime.now());
        workflowRepository.save(workflow);
        activeWorkflows.remove(workflowId);
        reviewIterations.remove(workflowId);
        log.info("Cancelled workflow {}", workflowId);
    }

    public void approveWorkflow(UUID workflowId) {
        Workflow workflow = getWorkflow(workflowId);
        if (workflow.getStatus() != WorkflowStatus.WAITING_FOR_APPROVAL) {
            throw new IllegalStateException("Workflow is not waiting for approval: " + workflowId);
        }
        // Continue with execution after approval
        WorkflowContext context = activeWorkflows.get(workflowId);
        if (context != null) {
            executeAgent(workflow, AgentType.EXECUTOR, context);
        }
    }

    private void executeAgent(Workflow workflow, AgentType agentType, WorkflowContext context) {
        Agent agent = agents.get(agentType);
        if (agent == null) {
            log.error("No agent found for type: {}", agentType);
            failWorkflow(workflow, "No agent found for type: " + agentType);
            return;
        }

        WorkflowStep step = createStep(workflow, agentType);
        workflow.setStatus(getStatusForAgent(agentType));
        workflowRepository.save(workflow);

        log.info("Executing agent {} for workflow {}", agentType, workflow.getId());

        try {
            long startTime = System.currentTimeMillis();
            agent.execute(context);
            long duration = System.currentTimeMillis() - startTime;

            step.setStatus(StepStatus.COMPLETED);
            step.setDuration(duration);
            step.setCompletedAt(LocalDateTime.now());
            stepRepository.save(step);

            // Publish event based on agent type
            publishEvent(workflow, agentType, context);

        } catch (Exception e) {
            log.error("Agent {} failed for workflow {}: {}", agentType, workflow.getId(), e.getMessage());
            step.setStatus(StepStatus.FAILED);
            step.setOutput(e.getMessage());
            stepRepository.save(step);
            failWorkflow(workflow, e.getMessage());
        }
    }

    private void publishEvent(Workflow workflow, AgentType agentType, WorkflowContext context) {
        UUID workflowId = workflow.getId();
        switch (agentType) {
            case RESEARCHER:
                eventBusService.publish(new ResearchCompleteEvent(this, workflowId, context));
                break;
            case PLANNER:
                eventBusService.publish(new PlanCompleteEvent(this, workflowId, context));
                break;
            case REVIEWER:
                eventBusService.publish(new ReviewCompleteEvent(this, workflowId, context));
                break;
            case EXECUTOR:
                eventBusService.publish(new ExecuteCompleteEvent(this, workflowId, context));
                break;
            case TEST_GENERATOR:
                eventBusService.publish(new TestCompleteEvent(this, workflowId, context));
                break;
            case CODE_REVIEWER:
                eventBusService.publish(new CodeReviewCompleteEvent(this, workflowId, context));
                break;
            case PR_CREATOR:
                eventBusService.publish(new PRCreateCompleteEvent(this, workflowId, context));
                break;
        }
    }

    // Event listeners for workflow progression
    @EventListener
    public void onResearchComplete(ResearchCompleteEvent event) {
        log.info("Research complete for workflow {}", event.getWorkflowId());
        Workflow workflow = getWorkflow(event.getWorkflowId());
        WorkflowContext context = event.getContext();
        executeAgent(workflow, AgentType.PLANNER, context);
    }

    @EventListener
    public void onPlanComplete(PlanCompleteEvent event) {
        log.info("Plan complete for workflow {}, starting review", event.getWorkflowId());
        Workflow workflow = getWorkflow(event.getWorkflowId());
        WorkflowContext context = event.getContext();
        executeAgent(workflow, AgentType.REVIEWER, context);
    }

    @EventListener
    public void onReviewComplete(ReviewCompleteEvent event) {
        UUID workflowId = event.getWorkflowId();
        WorkflowContext context = event.getContext();
        List<ReviewResult> feedback = context.getReviewFeedback();

        if (feedback.isEmpty()) {
            return;
        }

        ReviewResult latestReview = feedback.get(feedback.size() - 1);
        int confidence = latestReview.getConfidenceScore();
        int threshold = properties.getWorkflow().getConfidenceThreshold();
        int maxIterations = properties.getWorkflow().getMaxReviewIterations();
        int iterations = reviewIterations.getOrDefault(workflowId, new AtomicInteger(0)).incrementAndGet();

        if (confidence >= threshold) {
            // Plan approved, wait for human approval
            Workflow workflow = getWorkflow(workflowId);
            workflow.setStatus(WorkflowStatus.WAITING_FOR_APPROVAL);
            workflowRepository.save(workflow);
            log.info("Plan approved for workflow {} with confidence {}", workflowId, confidence);
        } else if (iterations < maxIterations) {
            // Refine plan
            log.info("Plan review iteration {}/{} for workflow {}, confidence: {}",
                    iterations, maxIterations, workflowId, confidence);
            Workflow workflow = getWorkflow(workflowId);
            executeAgent(workflow, AgentType.PLANNER, context);
        } else {
            // Max iterations reached, escalate to human
            Workflow workflow = getWorkflow(workflowId);
            workflow.setStatus(WorkflowStatus.WAITING_FOR_APPROVAL);
            workflowRepository.save(workflow);
            log.warn("Max review iterations reached for workflow {}, escalating to human", workflowId);
        }
    }

    @EventListener
    public void onExecuteComplete(ExecuteCompleteEvent event) {
        log.info("Execution complete for workflow {}, starting test generation", event.getWorkflowId());
        Workflow workflow = getWorkflow(event.getWorkflowId());
        WorkflowContext context = event.getContext();
        executeAgent(workflow, AgentType.TEST_GENERATOR, context);
    }

    @EventListener
    public void onTestComplete(TestCompleteEvent event) {
        log.info("Tests complete for workflow {}, starting code review", event.getWorkflowId());
        Workflow workflow = getWorkflow(event.getWorkflowId());
        WorkflowContext context = event.getContext();
        executeAgent(workflow, AgentType.CODE_REVIEWER, context);
    }

    @EventListener
    public void onCodeReviewComplete(CodeReviewCompleteEvent event) {
        UUID workflowId = event.getWorkflowId();
        WorkflowContext context = event.getContext();
        List<ReviewResult> feedback = context.getReviewFeedback();

        if (feedback.isEmpty()) {
            return;
        }

        ReviewResult latestReview = feedback.get(feedback.size() - 1);
        int confidence = latestReview.getConfidenceScore();
        int threshold = properties.getWorkflow().getConfidenceThreshold();

        if (confidence >= threshold) {
            // Code approved, create PR
            Workflow workflow = getWorkflow(workflowId);
            executeAgent(workflow, AgentType.PR_CREATOR, context);
        } else {
            // Re-execute with feedback
            log.info("Code review feedback for workflow {}, confidence: {}", workflowId, confidence);
            Workflow workflow = getWorkflow(workflowId);
            executeAgent(workflow, AgentType.EXECUTOR, context);
        }
    }

    @EventListener
    public void onPRCreateComplete(PRCreateCompleteEvent event) {
        UUID workflowId = event.getWorkflowId();
        log.info("PR created for workflow {}", workflowId);
        Workflow workflow = getWorkflow(workflowId);
        workflow.setStatus(WorkflowStatus.COMPLETED);
        workflow.setCompletedAt(LocalDateTime.now());
        workflowRepository.save(workflow);
        activeWorkflows.remove(workflowId);
        reviewIterations.remove(workflowId);
    }

    private WorkflowStep createStep(Workflow workflow, AgentType agentType) {
        WorkflowStep step = new WorkflowStep();
        step.setWorkflow(workflow);
        step.setAgentType(agentType);
        step.setStatus(StepStatus.IN_PROGRESS);
        return stepRepository.save(step);
    }

    private WorkflowStatus getStatusForAgent(AgentType agentType) {
        switch (agentType) {
            case RESEARCHER: return WorkflowStatus.RESEARCHING;
            case PLANNER: return WorkflowStatus.PLANNING;
            case REVIEWER: return WorkflowStatus.REVIEWING;
            case EXECUTOR: return WorkflowStatus.EXECUTING;
            case TEST_GENERATOR: return WorkflowStatus.TESTING;
            case CODE_REVIEWER: return WorkflowStatus.CODE_REVIEWING;
            case PR_CREATOR: return WorkflowStatus.CREATING_PR;
            default: return WorkflowStatus.CREATED;
        }
    }

    private void failWorkflow(Workflow workflow, String reason) {
        workflow.setStatus(WorkflowStatus.FAILED);
        workflow.setCompletedAt(LocalDateTime.now());
        workflowRepository.save(workflow);
        activeWorkflows.remove(workflow.getId());
        reviewIterations.remove(workflow.getId());
        log.error("Workflow {} failed: {}", workflow.getId(), reason);
    }
}
