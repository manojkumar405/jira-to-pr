package dev.manoj.jirato.pr.event;

import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;

import java.util.UUID;

public class PlanCompleteEvent extends AgentEvent {

    public PlanCompleteEvent(Object source, UUID workflowId, WorkflowContext context) {
        super(source, workflowId, AgentType.PLANNER, context);
    }
}
