package dev.manoj.jirato.pr.event;

import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;

import java.util.UUID;

public class ExecuteCompleteEvent extends AgentEvent {

    public ExecuteCompleteEvent(Object source, UUID workflowId, WorkflowContext context) {
        super(source, workflowId, AgentType.EXECUTOR, context);
    }
}
