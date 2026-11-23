package dev.manoj.jirato.pr.model;

import java.util.ArrayList;
import java.util.List;

public class PlanDocument {

    private String title;
    private String description;
    private String technicalSpec;
    private List<FileChangeSpec> fileChanges = new ArrayList<>();
    private List<String> acceptanceCriteria = new ArrayList<>();
    private String testStrategy;
    private List<String> risks = new ArrayList<>();
    private String htmlContent;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getTechnicalSpec() {
        return technicalSpec;
    }

    public void setTechnicalSpec(String technicalSpec) {
        this.technicalSpec = technicalSpec;
    }

    public List<FileChangeSpec> getFileChanges() {
        return fileChanges;
    }

    public void setFileChanges(List<FileChangeSpec> fileChanges) {
        this.fileChanges = fileChanges;
    }

    public List<String> getAcceptanceCriteria() {
        return acceptanceCriteria;
    }

    public void setAcceptanceCriteria(List<String> acceptanceCriteria) {
        this.acceptanceCriteria = acceptanceCriteria;
    }

    public String getTestStrategy() {
        return testStrategy;
    }

    public void setTestStrategy(String testStrategy) {
        this.testStrategy = testStrategy;
    }

    public List<String> getRisks() {
        return risks;
    }

    public void setRisks(List<String> risks) {
        this.risks = risks;
    }

    public String getHtmlContent() {
        return htmlContent;
    }

    public void setHtmlContent(String htmlContent) {
        this.htmlContent = htmlContent;
    }
}
