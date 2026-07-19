package com.norwegiancorgi.panoptes.agent.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.agent.AgentConfig;

import java.time.Instant;
import java.util.List;

public record AgentConfigResponse(
        String id,
        String name,
        String description,
        String jarFile,
        String className,
        JsonNode parameters,
        JsonNode inputSchema,
        JsonNode outputSchema,
        List<String> subscribesTo,
        String schedule,
        String createdBy,
        Instant createdAt,
        Instant updatedAt
) {
    public static AgentConfigResponse from(AgentConfig config) {
        return new AgentConfigResponse(
                config.getId(),
                config.getName(),
                config.getDescription(),
                config.getJarFile(),
                config.getClassName(),
                config.getParameters(),
                config.getInputSchema(),
                config.getOutputSchema(),
                config.getSubscribesTo(),
                config.getSchedule(),
                config.getCreatedBy(),
                config.getCreatedAt(),
                config.getUpdatedAt()
        );
    }
}
