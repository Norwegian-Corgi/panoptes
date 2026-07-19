package com.norwegiancorgi.panoptes.event;

import com.fasterxml.jackson.databind.JsonNode;

public record EventMessage(
        String sourceEventId,
        String sourceAgentId,
        String eventType,
        JsonNode payload
) {}
