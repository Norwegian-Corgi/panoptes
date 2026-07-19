package com.norwegiancorgi.panoptes.examples.hello;

import com.fasterxml.jackson.databind.JsonNode;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;

public class ThrowingAgent implements Agent {

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) {
        throw new IllegalStateException("intentional failure from ThrowingAgent");
    }
}
