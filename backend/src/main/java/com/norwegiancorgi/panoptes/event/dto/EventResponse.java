package com.norwegiancorgi.panoptes.event.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.event.Event;
import com.norwegiancorgi.panoptes.event.EventStatus;
import com.norwegiancorgi.panoptes.event.TriggerType;

import java.time.Instant;

public record EventResponse(
        String id,
        String agentId,
        String agentName,
        String eventType,
        TriggerType triggerType,
        String triggeredBy,
        JsonNode input,
        EventStatus status,
        JsonNode payload,
        String errorMessage,
        Long durationMs,
        Instant createdAt
) {
    public static EventResponse from(Event event) {
        return new EventResponse(
                event.getId(),
                event.getAgentId(),
                event.getAgentName(),
                event.getEventType(),
                event.getTriggerType(),
                event.getTriggeredBy(),
                event.getInput(),
                event.getStatus(),
                event.getPayload(),
                event.getErrorMessage(),
                event.getDurationMs(),
                event.getCreatedAt()
        );
    }
}
