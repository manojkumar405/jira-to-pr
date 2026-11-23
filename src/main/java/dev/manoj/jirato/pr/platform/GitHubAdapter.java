package dev.manoj.jirato.pr.platform;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.model.PlatformType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Component
public class GitHubAdapter implements PlatformAdapter {

    private static final Logger log = LoggerFactory.getLogger(GitHubAdapter.class);

    private final RestTemplate restTemplate;
    private final JiraToPrProperties properties;

    public GitHubAdapter(RestTemplate restTemplate, JiraToPrProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.GITHUB;
    }

    @Override
    public String createBranch(String branchName, String baseBranch) {
        log.info("Creating GitHub branch: {} from {}", branchName, baseBranch);
        // TODO: Implement GitHub API call to create branch
        return branchName;
    }

    @Override
    public void commitChanges(String branchName, String commitMessage, List<String> files) {
        log.info("Committing changes to GitHub branch: {}", branchName);
        // TODO: Implement GitHub API call to commit changes
    }

    @Override
    public String createPullRequest(String sourceBranch, String targetBranch, String title, String description) {
        log.info("Creating GitHub PR: {} from {} to {}", title, sourceBranch, targetBranch);
        JiraToPrProperties.Platform config = properties.getPlatforms().get("github");
        if (config == null || config.getToken() == null) {
            log.warn("GitHub configuration not found");
            return "";
        }
        // TODO: Implement GitHub API call to create PR
        return "https://github.com/pull/1";
    }

    @Override
    public void pushChanges(String branchName) {
        log.info("Pushing changes to GitHub branch: {}", branchName);
        // TODO: Implement git push
    }
}
