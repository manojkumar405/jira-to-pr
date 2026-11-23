package dev.manoj.jirato.pr.service;

import dev.manoj.jirato.pr.event.AgentEvent;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

@Service
public class EventBusService {

    private final ApplicationEventPublisher eventPublisher;

    public EventBusService(ApplicationEventPublisher eventPublisher) {
        this.eventPublisher = eventPublisher;
    }

    public void publish(AgentEvent event) {
        eventPublisher.publishEvent(event);
    }
}
