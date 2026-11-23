package dev.manoj.jirato.pr.controller;

import dev.manoj.jirato.pr.customization.CustomizationSource;
import dev.manoj.jirato.pr.customization.ProjectCustomization;
import dev.manoj.jirato.pr.customization.ProjectCustomizationService;
import dev.manoj.jirato.pr.model.PlanDocument;
import dev.manoj.jirato.pr.model.PlatformType;
import dev.manoj.jirato.pr.model.WorkflowContext;
import dev.manoj.jirato.pr.service.WorkflowService;
import dev.manoj.jirato.pr.workflow.Workflow;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/workflows")
public class WorkflowController {

    private final WorkflowService workflowService;
    private final ProjectCustomizationService customizationService;

    public WorkflowController(WorkflowService workflowService, ProjectCustomizationService customizationService) {
        this.workflowService = workflowService;
        this.customizationService = customizationService;
    }

    @PostMapping
    public ResponseEntity<Workflow> startWorkflow(@RequestBody Map<String, Object> request) {
        String jiraTicketId = request.get("jiraTicketId") != null ? request.get("jiraTicketId").toString() : null;
        String platform = request.get("platform") != null ? request.get("platform").toString() : "GITHUB";
        String repositoryPath = request.get("repositoryPath") != null ? request.get("repositoryPath").toString() : null;
        String remoteConfigUrl = request.get("remoteConfigUrl") != null ? request.get("remoteConfigUrl").toString() : null;
        List<String> customizationSourceList = request.get("customizationSources") != null
                ? (List<String>) request.get("customizationSources")
                : null;

        if (jiraTicketId == null || jiraTicketId.isBlank()) {
            return ResponseEntity.badRequest().build();
        }

        PlatformType platformType = PlatformType.valueOf(platform.toUpperCase());

        // Parse customization sources — if provided, filter to only those sources
        Set<CustomizationSource> sources = null;
        if (customizationSourceList != null && !customizationSourceList.isEmpty()) {
            sources = customizationSourceList.stream()
                    .map(String::toUpperCase)
                    .filter(s -> Arrays.stream(CustomizationSource.values())
                            .anyMatch(src -> src.name().equals(s)))
                    .map(CustomizationSource::valueOf)
                    .collect(Collectors.toSet());
        }

        Workflow workflow = workflowService.startWorkflow(
                jiraTicketId, platformType, repositoryPath, remoteConfigUrl, sources);
        return ResponseEntity.ok(workflow);
    }

    @GetMapping("/{id}")
    public ResponseEntity<Workflow> getWorkflow(@PathVariable UUID id) {
        Workflow workflow = workflowService.getWorkflow(id);
        return ResponseEntity.ok(workflow);
    }

    @GetMapping
    public ResponseEntity<List<Workflow>> listWorkflows() {
        List<Workflow> workflows = workflowService.listWorkflows();
        return ResponseEntity.ok(workflows);
    }

    @GetMapping(value = "/{id}/plan", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> getPlanHtml(@PathVariable UUID id) {
        PlanDocument plan = workflowService.getPlan(id);
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(plan.getHtmlContent());
    }

    @PostMapping("/{id}/approve")
    public ResponseEntity<Void> approveWorkflow(@PathVariable UUID id) {
        workflowService.approveWorkflow(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<Void> cancelWorkflow(@PathVariable UUID id) {
        workflowService.cancelWorkflow(id);
        return ResponseEntity.ok().build();
    }

    // ==================== Customization Endpoints ====================

    @PostMapping("/customization/detect")
    public ResponseEntity<ProjectCustomization> detectCustomization(@RequestBody Map<String, String> request) {
        String repositoryPath = request.get("repositoryPath");
        ProjectCustomization detected = customizationService.autoDetect(repositoryPath);
        return ResponseEntity.ok(detected);
    }

    @PostMapping("/customization/generate")
    public ResponseEntity<ProjectCustomization> generateCustomization(@RequestBody Map<String, String> request) {
        String repositoryPath = request.get("repositoryPath");
        ProjectCustomization generated = customizationService.aiAnalyze(repositoryPath);
        return ResponseEntity.ok(generated);
    }

    @PostMapping("/customization/fetch-remote")
    public ResponseEntity<ProjectCustomization> fetchRemoteCustomization(@RequestBody Map<String, String> request) {
        String url = request.get("url");
        ProjectCustomization remote = customizationService.fetchRemote(url);
        return ResponseEntity.ok(remote);
    }

    @PostMapping("/customization/parse-markdown")
    public ResponseEntity<ProjectCustomization> parseMarkdownCustomization(@RequestBody Map<String, String> request) {
        String repositoryPath = request.get("repositoryPath");
        ProjectCustomization parsed = customizationService.parseMarkdown(repositoryPath);
        return ResponseEntity.ok(parsed);
    }
}
