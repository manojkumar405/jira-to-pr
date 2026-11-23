package dev.manoj.jirato.pr.model;

import java.util.ArrayList;
import java.util.List;

public class TestReport {

    private int totalTests;
    private int passedTests;
    private int failedTests;
    private int skippedTests;
    private double coveragePercentage;
    private List<String> failedTestNames = new ArrayList<>();
    private List<String> uncoveredClasses = new ArrayList<>();
    private String reportUrl;

    public int getTotalTests() {
        return totalTests;
    }

    public void setTotalTests(int totalTests) {
        this.totalTests = totalTests;
    }

    public int getPassedTests() {
        return passedTests;
    }

    public void setPassedTests(int passedTests) {
        this.passedTests = passedTests;
    }

    public int getFailedTests() {
        return failedTests;
    }

    public void setFailedTests(int failedTests) {
        this.failedTests = failedTests;
    }

    public int getSkippedTests() {
        return skippedTests;
    }

    public void setSkippedTests(int skippedTests) {
        this.skippedTests = skippedTests;
    }

    public double getCoveragePercentage() {
        return coveragePercentage;
    }

    public void setCoveragePercentage(double coveragePercentage) {
        this.coveragePercentage = coveragePercentage;
    }

    public List<String> getFailedTestNames() {
        return failedTestNames;
    }

    public void setFailedTestNames(List<String> failedTestNames) {
        this.failedTestNames = failedTestNames;
    }

    public List<String> getUncoveredClasses() {
        return uncoveredClasses;
    }

    public void setUncoveredClasses(List<String> uncoveredClasses) {
        this.uncoveredClasses = uncoveredClasses;
    }

    public String getReportUrl() {
        return reportUrl;
    }

    public void setReportUrl(String reportUrl) {
        this.reportUrl = reportUrl;
    }

    public boolean isAllTestsPassed() {
        return failedTests == 0 && totalTests > 0;
    }

    public boolean meetsCoverageThreshold(double threshold) {
        return coveragePercentage >= threshold;
    }
}
