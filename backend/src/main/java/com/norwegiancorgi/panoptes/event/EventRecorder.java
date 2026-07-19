package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.agent.AgentConfig;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
public class EventRecorder {

    private static final String MVP_SUBJECT_ID = "root";

    private final EventRepository repository;

    public EventRecorder(EventRepository repository) {
        this.repository = repository;
    }

    public Event recordSuccess(AgentConfig config, TriggerType triggerType,
                               JsonNode input, JsonNode payload, long durationMs) {
        return repository.save(baseEvent(config, triggerType, input, durationMs)
                .status(EventStatus.SUCCESS)
                .payload(payload)
                .build());
    }

    public Event recordFailure(AgentConfig config, TriggerType triggerType,
                               JsonNode input, String errorMessage, long durationMs) {
        return repository.save(baseEvent(config, triggerType, input, durationMs)
                .status(EventStatus.FAILED)
                .errorMessage(errorMessage)
                .build());
    }

    private Event.EventBuilder baseEvent(AgentConfig config, TriggerType triggerType,
                                         JsonNode input, long durationMs) {
        return Event.builder()
                .agentId(config.getId())
                .agentName(config.getName())
                .eventType("agent." + config.getName())
                .triggerType(triggerType)
                .triggeredBy(MVP_SUBJECT_ID)
                .input(input)
                .durationMs(durationMs)
                .createdAt(Instant.now());
    }
}
