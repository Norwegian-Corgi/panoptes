package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.agent.AgentConfig;
import com.norwegiancorgi.panoptes.auth.CurrentUser;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class EventRecorder {

    private final EventRepository repository;
    private final EventPublisher publisher;

    public EventRecorder(EventRepository repository, EventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    public Event recordSuccess(AgentConfig config, TriggerType triggerType,
                               JsonNode input, JsonNode payload, long durationMs) {
        Event saved = repository.save(baseEvent(config, triggerType, input, durationMs)
                .status(EventStatus.SUCCESS)
                .payload(payload)
                .build());
        publisher.publish(saved);
        return saved;
    }

    public Event recordFailure(AgentConfig config, TriggerType triggerType,
                               JsonNode input, String errorMessage, long durationMs) {
        return repository.save(baseEvent(config, triggerType, input, durationMs)
                .status(EventStatus.FAILED)
                .errorMessage(errorMessage)
                .build());
    }

    public Event recordSkipped(AgentConfig config, TriggerType triggerType,
                               JsonNode input, long durationMs) {
        return repository.save(baseEvent(config, triggerType, input, durationMs)
                .status(EventStatus.SKIPPED)
                .build());
    }

    private Event.EventBuilder baseEvent(AgentConfig config, TriggerType triggerType,
                                         JsonNode input, long durationMs) {
        return Event.builder()
                .agentId(config.getId())
                .agentName(config.getName())
                .eventType("agent." + config.getName())
                .triggerType(triggerType)
                .triggeredBy(CurrentUser.name())
                .input(input)
                .durationMs(durationMs)
                .createdAt(Instant.now());
    }
}
