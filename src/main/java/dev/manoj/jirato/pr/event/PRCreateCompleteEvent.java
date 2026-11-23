package dev.manoj.jirato.pr.event;

import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;

import java.util.UUID;

public class PRCreateCompleteEvent extends AgentEvent {

    public PRCreateCompleteEvent(Object source, UUID workflowId, WorkflowContext context) {
        super(source, workflowId, AgentType.PR_CREATOR, context);
    }
}
