package com.norwegiancorgi.panoptes.agents;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.sdk.Agent;

public record AgentTypeDefinition(
        String id,
        String displayName,
        String description,
        Class<? extends Agent> agentClass,
        JsonNode defaultInputSchema,
        JsonNode defaultOutputSchema,
        JsonNode defaultParameters
) {}
