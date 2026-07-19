package com.norwegiancorgi.panoptes.examples.hello;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.JsonNodeFactory;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.norwegiancorgi.panoptes.sdk.Agent;
import com.norwegiancorgi.panoptes.sdk.AgentContext;

public class HelloAgent implements Agent {

    @Override
    public JsonNode execute(JsonNode input, AgentContext context) {
        String name = input.path("name").asText("world");
        String greeting = context.getParameters().path("greeting").asText("hello");

        context.getLogger().info("greeting {}", name);

        ObjectNode out = JsonNodeFactory.instance.objectNode();
        out.put("message", greeting + ", " + name);
        return out;
    }
}
