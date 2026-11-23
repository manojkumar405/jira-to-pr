package dev.manoj.jirato.pr.agent;

import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;

public interface Agent {

    AgentType getType();

    void execute(WorkflowContext context);

    default void review(WorkflowContext context) {
        throw new UnsupportedOperationException("Review not supported by this agent");
    }

    default String getName() {
        return getType().name();
    }
}
