package dev.manoj.jirato.pr.platform;

import dev.manoj.jirato.pr.config.JiraToPrProperties;
import dev.manoj.jirato.pr.model.PlatformType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.List;

@Component
public class BitbucketAdapter implements PlatformAdapter {

    private static final Logger log = LoggerFactory.getLogger(BitbucketAdapter.class);

    private final RestTemplate restTemplate;
    private final JiraToPrProperties properties;

    public BitbucketAdapter(RestTemplate restTemplate, JiraToPrProperties properties) {
        this.restTemplate = restTemplate;
        this.properties = properties;
    }

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.BITBUCKET;
    }

    @Override
    public String createBranch(String branchName, String baseBranch) {
        log.info("Creating Bitbucket branch: {} from {}", branchName, baseBranch);
        // TODO: Implement Bitbucket API call
        return branchName;
    }

    @Override
    public void commitChanges(String branchName, String commitMessage, List<String> files) {
        log.info("Committing changes to Bitbucket branch: {}", branchName);
        // TODO: Implement Bitbucket API call
    }

    @Override
    public String createPullRequest(String sourceBranch, String targetBranch, String title, String description) {
        log.info("Creating Bitbucket PR: {} from {} to {}", title, sourceBranch, targetBranch);
        // TODO: Implement Bitbucket API call
        return "https://bitbucket.org/pull-requests/1";
    }

    @Override
    public void pushChanges(String branchName) {
        log.info("Pushing changes to Bitbucket branch: {}", branchName);
        // TODO: Implement git push
    }
}
