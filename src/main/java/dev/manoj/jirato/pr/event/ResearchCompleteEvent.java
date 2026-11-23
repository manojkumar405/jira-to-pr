package dev.manoj.jirato.pr.event;

import dev.manoj.jirato.pr.model.AgentType;
import dev.manoj.jirato.pr.model.WorkflowContext;

import java.util.UUID;

public class ResearchCompleteEvent extends AgentEvent {

    public ResearchCompleteEvent(Object source, UUID workflowId, WorkflowContext context) {
        super(source, workflowId, AgentType.RESEARCHER, context);
    }
}
