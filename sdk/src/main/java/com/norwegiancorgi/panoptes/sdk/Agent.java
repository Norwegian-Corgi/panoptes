package com.norwegiancorgi.panoptes.sdk;

import com.fasterxml.jackson.databind.JsonNode;

public interface Agent {
    JsonNode execute(JsonNode input, AgentContext context) throws Exception;
}
