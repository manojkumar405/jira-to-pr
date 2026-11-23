package dev.manoj.jirato.pr.model;

import dev.manoj.jirato.pr.customization.ProjectCustomization;

import java.util.ArrayList;
import java.util.List;

public class WorkflowContext {

    private JiraTicket jiraDetails;
    private String researchSummary;
    private PlanDocument plan;
    private List<FileChange> codeChanges = new ArrayList<>();
    private TestReport testResults;
    private List<ReviewResult> reviewFeedback = new ArrayList<>();
    private String prUrl;
    private String branchName;
    private String repositoryPath;
    private ProjectCustomization projectCustomization;

    public JiraTicket getJiraDetails() {
        return jiraDetails;
    }

    public void setJiraDetails(JiraTicket jiraDetails) {
        this.jiraDetails = jiraDetails;
    }

    public String getResearchSummary() {
        return researchSummary;
    }

    public void setResearchSummary(String researchSummary) {
        this.researchSummary = researchSummary;
    }

    public PlanDocument getPlan() {
        return plan;
    }

    public void setPlan(PlanDocument plan) {
        this.plan = plan;
    }

    public List<FileChange> getCodeChanges() {
        return codeChanges;
    }

    public void setCodeChanges(List<FileChange> codeChanges) {
        this.codeChanges = codeChanges;
    }

    public TestReport getTestResults() {
        return testResults;
    }

    public void setTestResults(TestReport testResults) {
        this.testResults = testResults;
    }

    public List<ReviewResult> getReviewFeedback() {
        return reviewFeedback;
    }

    public void setReviewFeedback(List<ReviewResult> reviewFeedback) {
        this.reviewFeedback = reviewFeedback;
    }

    public String getPrUrl() {
        return prUrl;
    }

    public void setPrUrl(String prUrl) {
        this.prUrl = prUrl;
    }

    public String getBranchName() {
        return branchName;
    }

    public void setBranchName(String branchName) {
        this.branchName = branchName;
    }

    public String getRepositoryPath() {
        return repositoryPath;
    }

    public void setRepositoryPath(String repositoryPath) {
        this.repositoryPath = repositoryPath;
    }

    public ProjectCustomization getProjectCustomization() {
        return projectCustomization;
    }

    public void setProjectCustomization(ProjectCustomization projectCustomization) {
        this.projectCustomization = projectCustomization;
    }
}
