package dev.manoj.jirato.pr.platform;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.model.PlatformType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Component
public class GitLabAdapter implements PlatformAdapter {

    private static final Logger log = LoggerFactory.getLogger(GitLabAdapter.class);

    private final RestTemplate restTemplate;
    private final JiraToPrProperties properties;

    public GitLabAdapter(RestTemplate restTemplate, JiraToPrProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.GITLAB;
    }

    @Override
    public String createBranch(String branchName, String baseBranch) {
        log.info("Creating GitLab branch: {} from {}", branchName, baseBranch);
        // TODO: Implement GitLab API call
        return branchName;
    }

    @Override
    public void commitChanges(String branchName, String commitMessage, List<String> files) {
        log.info("Committing changes to GitLab branch: {}", branchName);
        // TODO: Implement GitLab API call
    }

    @Override
    public String createPullRequest(String sourceBranch, String targetBranch, String title, String description) {
        log.info("Creating GitLab MR: {} from {} to {}", title, sourceBranch, targetBranch);
        // TODO: Implement GitLab API call
        return "https://gitlab.com/merge_requests/1";
    }

    @Override
    public void pushChanges(String branchName) {
        log.info("Pushing changes to GitLab branch: {}", branchName);
        // TODO: Implement git push
    }
}
