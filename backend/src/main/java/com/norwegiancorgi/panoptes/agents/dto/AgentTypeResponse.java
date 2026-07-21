package com.norwegiancorgi.panoptes.agents.dto;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.agents.AgentTypeDefinition;

public record AgentTypeResponse(
        String id,
        String displayName,
        String description,
        JsonNode defaultInputSchema,
        JsonNode defaultOutputSchema,
        JsonNode defaultParameters
) {
    public static AgentTypeResponse from(AgentTypeDefinition def) {
        return new AgentTypeResponse(
                def.id(),
                def.displayName(),
                def.description(),
                def.defaultInputSchema(),
                def.defaultOutputSchema(),
                def.defaultParameters()
        );
    }
}
