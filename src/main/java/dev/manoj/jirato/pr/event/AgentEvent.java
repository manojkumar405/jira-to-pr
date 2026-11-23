package dev.manoj.jirato.pr.event;

import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;
import org.springframework.context.ApplicationEvent;

import java.util.UUID;

public abstract class AgentEvent extends ApplicationEvent {

    private final UUID workflowId;
    private final AgentType agentType;
    private final WorkflowContext context;

    protected AgentEvent(Object source, UUID workflowId, AgentType agentType, WorkflowContext context) {
        super(source);
        this.workflowId = workflowId;
        this.agentType = agentType;
        this.context = context;
    }

    public UUID getWorkflowId() {
        return workflowId;
    }

    public AgentType getAgentType() {
        return agentType;
    }

    public WorkflowContext getContext() {
        return context;
    }
}
