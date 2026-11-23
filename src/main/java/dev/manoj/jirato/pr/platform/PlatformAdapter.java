package dev.manoj.jirato.pr.platform;

import dev.manoj.jirato.pr.model.PlatformType;

import java.util.List;
import java.util.Map;

public interface PlatformAdapter {

    PlatformType getPlatformType();

    default Map<String, Object> fetchTicket(String ticketId) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default List<Map<String, Object>> searchKnowledgeBase(String query) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default String createBranch(String branchName, String baseBranch) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default void commitChanges(String branchName, String commitMessage, List<String> files) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default String createPullRequest(String sourceBranch, String targetBranch, String title, String description) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default void pushChanges(String branchName) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default Map<String, Object> getPullRequest(String prId) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }

    default void addPullRequestComment(String prId, String comment) {
        throw new UnsupportedOperationException("Not supported by " + getPlatformType());
    }
}
